#--- #!/usr/bin/env bash
# Azure Monitor (Log Analytics + Application Insights) functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

# Installs the application-insights CLI extension if it is not present.
az_otel_extension_ensure() {
    log "Checking the 'application-insights' CLI extension ..."
    if az extension show --name application-insights >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        log "Installing the 'application-insights' CLI extension ..."
        if ! az extension add --name application-insights --yes --output none; then
            error "Failed to install the 'application-insights' CLI extension."
        fi
        printf ' INSTALLED.'
    fi
}

az_otel_create() {
    local WORKSPACE_NAME="${1}"
    local APP_INSIGHTS_NAME="${2}"

    az_otel_extension_ensure

    # Default retention per stage (days).
    local WORKSPACE_RETENTION_DEF TABLE_RETENTION_DEF
    case "${gAZ_STAGE}" in
        dev)
            WORKSPACE_RETENTION_DEF="30"
            TABLE_RETENTION_DEF="7"
            ;;
        hml)
            WORKSPACE_RETENTION_DEF="30"
            TABLE_RETENTION_DEF="30"
            ;;
        prd)
            WORKSPACE_RETENTION_DEF="90"
            TABLE_RETENTION_DEF="90"
            ;;
        *)
            WORKSPACE_RETENTION_DEF="30"
            TABLE_RETENTION_DEF="30"
            ;;
    esac

    local WORKSPACE_RETENTION TABLE_RETENTION
    WORKSPACE_RETENTION="$(get_parameter_opt "otel.workspaceRetention" "${WORKSPACE_RETENTION_DEF}")"
    TABLE_RETENTION="$(get_parameter_opt "otel.tableRetention" "${TABLE_RETENTION_DEF}")"

    # -----------------------------------------------------------------------
    # Log Analytics workspace.
    # Subscription limits: https://docs.microsoft.com/en-us/azure/azure-resource-manager/management/azure-subscription-service-limits#log-analytics-workspaces.
    # -----------------------------------------------------------------------
    log "Checking the Log Analytics WORKSPACE '${WORKSPACE_NAME}' ..."
    local WORKSPACE_ID
    WORKSPACE_ID="$(az monitor log-analytics workspace show \
        --resource-group "${gAZ_RG}" \
        --workspace-name "${WORKSPACE_NAME}" \
        --query id \
        --output tsv \
        2>/dev/null || true)"
    if [[ -n "${WORKSPACE_ID}" ]]; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.OperationalInsights"
        log "Creating the Log Analytics WORKSPACE '${WORKSPACE_NAME}' in '${gAZ_LOCATION}' ..."
        if ! az monitor log-analytics workspace create \
            --resource-group "${gAZ_RG}" \
            --workspace-name "${WORKSPACE_NAME}" \
            --location "${gAZ_LOCATION}" \
            --output none; then
            error "Failed to create the Log Analytics WORKSPACE '${WORKSPACE_NAME}' in '${gAZ_LOCATION}'."
        fi
        printf ' CREATED.'

        # Retention is a property of the Azure Monitor resources, never of the application.
        log "Updating the Log Analytics WORKSPACE RETENTION to ${WORKSPACE_RETENTION} days ..."
        if ! az monitor log-analytics workspace update \
            --resource-group "${gAZ_RG}" \
            --workspace-name "${WORKSPACE_NAME}" \
            --retention-time "${WORKSPACE_RETENTION}" \
            --output none; then
            warn "Could not set the workspace RETENTION to ${WORKSPACE_RETENTION} days. Set it manually under\n\tLog Analytics workspace > Usage and estimated costs > Data Retention."
        fi
        printf ' UPDATED.'

        set_resource ".app.${gAZ_STAGE}.otel.workspace.name" "${WORKSPACE_NAME}"

        WORKSPACE_ID="$(az monitor log-analytics workspace show \
            --resource-group "${gAZ_RG}" \
            --workspace-name "${WORKSPACE_NAME}" \
            --query id \
            --output tsv)"
    fi
    log "Log Analytics workspace ID: ${WORKSPACE_ID}"

    # -----------------------------------------------------------------------
    # Application Insights resource (workspace-based).
    # -----------------------------------------------------------------------
    log "Checking the Application Insights (workspace-based): '${APP_INSIGHTS_NAME}' ..."
    if az monitor app-insights component show \
        --resource-group "${gAZ_RG}" \
        --app "${APP_INSIGHTS_NAME}" \
        --output none 2>/dev/null; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.Insights"
        log "Creating the Application Insights '${APP_INSIGHTS_NAME}' in '${gAZ_LOCATION}' ..."
        if ! az monitor app-insights component create \
            --resource-group "${gAZ_RG}" \
            --app "${APP_INSIGHTS_NAME}" \
            --location "${gAZ_LOCATION}" \
            --workspace "${WORKSPACE_ID}" \
            --application-type web \
            --output none; then
            error "Failed to create the Application Insights '${APP_INSIGHTS_NAME}' in '${gAZ_LOCATION}'."
        fi
        printf ' CREATED.'

        set_resource ".app.${gAZ_STAGE}.otel.appInsights.name" "${APP_INSIGHTS_NAME}"

        # The App* tables created by Application Insights keep data for 90 days by default and do NOT
        # follow the workspace default, so lower them explicitly. The tables only exist after the first
        # telemetry arrived; re-run this script once the app has sent some.
        log "Checking the Application Insights table RETENTION ..."
        local APP_TABLES
        APP_TABLES="$(az monitor log-analytics workspace table list \
            --resource-group "${gAZ_RG}" \
            --workspace-name "${WORKSPACE_NAME}" \
            --query "[?starts_with(name, 'App')].name" \
            --output tsv || true)"
        if [[ -z "${APP_TABLES}" ]]; then
            printf ' NO TABLES YET.'
            warn "No App* tables in the workspace yet (no telemetry has been ingested)."
            warn "Start the app in this environment, send a request, then re-run this script to apply"
            warn "the ${TABLE_RETENTION}-day retention to AppRequests/AppDependencies/AppTraces/AppMetrics."
        else
            printf ' TABLES ALREADY EXISTS.'
            # Retention is a property of the Azure Monitor resources, never of the application.
            log "Setting the Application Insights Tables RETENTION (it may take a few minutes):\n"
            local TABLE
            for TABLE in ${APP_TABLES}; do
                # -1 for total retention means "same as interactive retention": no archive, no extra cost.
                az monitor log-analytics workspace table update \
                    --resource-group "${gAZ_RG}" \
                    --workspace-name "${WORKSPACE_NAME}" \
                    --name "${TABLE}" \
                    --retention-time "${TABLE_RETENTION}" \
                    --total-retention-time -1 \
                    --output none
                printf '    %s -> %s days\n' "${TABLE}" "${TABLE_RETENTION}"
            done
            log "Application Insights Tables RETENTION updated."
        fi
    fi
}

az_otel_delete() {
    local WORKSPACE_NAME="${1}"
    local APP_INSIGHTS_NAME="${2}"

    az_otel_extension_ensure

    log "Checking Application Insights: '${APP_INSIGHTS_NAME}' ..."
    if az monitor app-insights component show \
        --resource-group "${gAZ_RG}" \
        --app "${APP_INSIGHTS_NAME}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting Application Insights: '${APP_INSIGHTS_NAME}' ..."
        az monitor app-insights component delete \
            --resource-group "${gAZ_RG}" \
            --app "${APP_INSIGHTS_NAME}" \
            --output none
        printf " DELETED."
    else
        printf " DOES NOT EXISTS!"
    fi

    log "Checking Log Analytics Workspace: '${WORKSPACE_NAME}' ..."
    if az monitor log-analytics workspace show \
        --resource-group "${gAZ_RG}" \
        --workspace-name "${WORKSPACE_NAME}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting Log Analytics Workspace: '${WORKSPACE_NAME}' ..."
        printf "\n"
        az monitor log-analytics workspace delete \
            --resource-group "${gAZ_RG}" \
            --workspace-name "${WORKSPACE_NAME}" \
            --force true \
            --yes \
            --output none
        printf " DELETED."

        del_resource ".app.${gAZ_STAGE}.otel"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
