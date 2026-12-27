#--- #!/usr/bin/env bash
# Azure Cosmos DB functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

# Resolves a parameter path. A stage value overrides the app default.
az_cosmosdb_param_path() {
    local SHORT_PATH="${1}"
    local STAGE_PATH=".app.${gAZ_STAGE}.${SHORT_PATH}"
    if yq -e "${STAGE_PATH}" "${gPARAMETERS_FILE}" >/dev/null 2>&1; then
        printf '%s\n' "${STAGE_PATH}"
        return 0
    fi
    printf '.app.%s\n' "${SHORT_PATH}"
}

# Converts a JSON object into az CLI arguments.
# Each key becomes --kebab-case with its value.
# A list of objects becomes repeated --flag key=value groups.
# Another object becomes a JSON string. "tags" becomes key=value pairs.
# KEYS_TO_SKIP is a comma-separated list of keys to ignore.
az_cosmosdb_json_to_args() {
    local JSON="${1}"
    local KEYS_TO_SKIP="${2:-}"

    jq -r --arg skipKeys "${KEYS_TO_SKIP}" '
        def kebab:
            gsub("(?<a>[a-z0-9])(?<b>[A-Z])"; "\(.a)-\(.b)") | ascii_downcase;

        def make_args($key; $value):
            ("--" + ($key | kebab)) as $flag
            | ($value | type) as $type
            | if $type == "boolean" or $type == "number" or $type == "string" then
                  [$flag, ($value | tostring)]
              elif $type == "array" then
                  if ($value | length) == 0 then []
                  elif ($value[0] | type) == "object" then
                      $value
                      | map([$flag] + [to_entries[] | "\(.key)=\(.value)"])
                      | add
                  else
                      [$flag] + ($value | map(tostring))
                  end
              elif $type == "object" then
                  if $key == "tags" then
                      [$flag] + ($value | to_entries | map("\(.key)=\(.value)"))
                  else
                      [$flag, ($value | tojson)]
                  end
              else [] end;

        ($skipKeys | split(",") | map(select(length > 0))) as $skip
        | to_entries
        | map(select(.key as $key | ($skip | index($key)) == null))
        | map(select(.value != null and .value != ""))
        | map(make_args(.key; .value))
        | add // []
        | .[]
    ' <<< "${JSON}" | tr -d '\r'
}

az_cosmosdb_set_endpoint() {
    local COSMOSDB_NAME="${1}"

    local COSMOSDB_ENDPOINT COSMOSDB_KEY
    log "Reading the Cosmos DB ENDPOINT of '${COSMOSDB_NAME}' ..."
    COSMOSDB_ENDPOINT="$(az cosmosdb show \
        --name "${COSMOSDB_NAME}" \
        --resource-group "${gAZ_RG}" \
        --query documentEndpoint \
        --output tsv)"
    if [[ -z "${COSMOSDB_ENDPOINT}" ]]; then
        error "Could not read the Cosmos DB ENDPOINT of '${COSMOSDB_NAME}'."
    fi
    printf ' OK.'
    set_resource ".app.${gAZ_STAGE}.cosmosdb.endpoint" "${COSMOSDB_ENDPOINT}"

    log "Reading the Cosmos DB KEY of '${COSMOSDB_NAME}' ..."
    COSMOSDB_KEY="$(az cosmosdb keys list \
        --name "${COSMOSDB_NAME}" \
        --resource-group "${gAZ_RG}" \
        --query primaryMasterKey \
        --output tsv)"
    if [[ -z "${COSMOSDB_KEY}" ]]; then
        error "Could not read the Cosmos DB KEY of '${COSMOSDB_NAME}'."
    fi
    printf ' OK.'
    set_resource ".app.${gAZ_STAGE}.cosmosdb.key" "${COSMOSDB_KEY}"
}

az_cosmosdb_account_create() {
    local COSMOSDB_NAME="${1}"

    local CAPACITY_MODE CONSISTENCY_LEVEL
    CAPACITY_MODE="$(get_parameter_opt "cosmosdb.capacityMode" "Provisioned")"
    CONSISTENCY_LEVEL="$(get_parameter_opt "cosmosdb.consistencyLevel" "Session")"

    local ACCOUNT_PATH ACCOUNT_JSON
    ACCOUNT_PATH="$(az_cosmosdb_param_path "cosmosdb.account")"
    ACCOUNT_JSON="$(yq -o=json -I=0 "${ACCOUNT_PATH} // {}" "${gPARAMETERS_FILE}")"

    local args=()
    local arg
    while IFS= read -r arg; do
        args+=("${arg}")
    done < <(az_cosmosdb_json_to_args "${ACCOUNT_JSON}")

    if ! jq -e 'has("defaultConsistencyLevel")' <<< "${ACCOUNT_JSON}" >/dev/null; then
        args+=(--default-consistency-level "${CONSISTENCY_LEVEL}")
    fi
    if ! jq -e 'has("capabilities")' <<< "${ACCOUNT_JSON}" >/dev/null; then
        if [[ "${CAPACITY_MODE,,}" == "serverless" ]]; then
            args+=(--capabilities EnableServerless)
        fi
    fi
    if ! jq -e 'has("locations")' <<< "${ACCOUNT_JSON}" >/dev/null; then
        args+=(--locations "regionName=${gAZ_LOCATION}" failoverPriority=0 isZoneRedundant=False)
    fi

    log "Creating the Cosmos DB '${COSMOSDB_NAME}' ..."
    printf '\n'
    az cosmosdb create \
        --name "${COSMOSDB_NAME}" \
        --resource-group "${gAZ_RG}" \
        "${args[@]}" \
        --output none
    printf ' CREATED.'
    set_resource ".app.${gAZ_STAGE}.cosmosdb.name" "${COSMOSDB_NAME}"
    az_cosmosdb_set_endpoint "${COSMOSDB_NAME}"
}

az_cosmosdb_database_ensure() {
    local COSMOSDB_NAME="${1}"

    local CAPACITY_MODE COSMOSDB_DATABASE
    CAPACITY_MODE="$(get_parameter_opt "cosmosdb.capacityMode" "Provisioned")"
    COSMOSDB_DATABASE="$(get_parameter_opt "cosmosdb.database.name")"

    log "Checking the Cosmos DB Database '${COSMOSDB_DATABASE}' ..."
    if az cosmosdb sql database show \
        --account-name "${COSMOSDB_NAME}" \
        --name "${COSMOSDB_DATABASE}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
        return 0
    fi
    printf ' DOES NOT EXISTS!'

    local DB_PATH DB_JSON
    DB_PATH="$(az_cosmosdb_param_path "cosmosdb.database")"
    DB_JSON="$(yq -o=json -I=0 "${DB_PATH} // {}" "${gPARAMETERS_FILE}")"

    local SKIP_KEYS="name,containers"
    if [[ "${CAPACITY_MODE,,}" == "serverless" ]]; then
        SKIP_KEYS="${SKIP_KEYS},throughput,maxThroughput"
    fi

    local args=()
    local arg
    while IFS= read -r arg; do
        args+=("${arg}")
    done < <(az_cosmosdb_json_to_args "${DB_JSON}" "${SKIP_KEYS}")

    log "Creating the Cosmos DB Database '${COSMOSDB_DATABASE}' ..."
    printf '\n'
    az cosmosdb sql database create \
        --account-name "${COSMOSDB_NAME}" \
        --name "${COSMOSDB_DATABASE}" \
        --resource-group "${gAZ_RG}" \
        "${args[@]}" \
        --output none
    printf ' CREATED.'
    set_resource ".app.${gAZ_STAGE}.cosmosdb.database.name" "${COSMOSDB_DATABASE}"
}

# Creates one container when it does not exist.
# > az_cosmosdb_container_ensure STATE_PATH JSON CONTAINER_NAME ACCOUNT DATABASE RG
az_cosmosdb_container_ensure() {
    local STATE_PATH="${1}"
    local CONTAINER_JSON="${2}"
    local COSMOSDB_CONTAINER="${3}"
    local COSMOSDB_NAME="${4}"
    local COSMOSDB_DATABASE="${5}"
    local COSMOSDB_RG="${6}"

    log "Checking the Cosmos DB Container '${COSMOSDB_CONTAINER}' ..."
    if az cosmosdb sql container show \
        --name "${COSMOSDB_CONTAINER}" \
        --database-name "${COSMOSDB_DATABASE}" \
        --account-name "${COSMOSDB_NAME}" \
        --resource-group "${COSMOSDB_RG}" \
        >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
        return 0
    fi
    printf ' DOES NOT EXISTS!'

    local CAPACITY_MODE
    CAPACITY_MODE="$(get_parameter_opt "cosmosdb.capacityMode" "Provisioned")"

    local SKIP_KEYS="name,lease,indexingMode,indexingPolicy"
    if [[ "${CAPACITY_MODE,,}" == "serverless" ]]; then
        SKIP_KEYS="${SKIP_KEYS},throughput,maxThroughput"
    fi

    local args=()
    local arg
    while IFS= read -r arg; do
        args+=("${arg}")
    done < <(az_cosmosdb_json_to_args "${CONTAINER_JSON}" "${SKIP_KEYS}")

    # Use indexingPolicy when present. Else build the policy from indexingMode.
    local INDEXING_TYPE INDEXING_POLICY INDEXING_MODE
    INDEXING_TYPE="$(jq -j -r '.indexingPolicy | type' <<< "${CONTAINER_JSON}")"
    INDEXING_POLICY=""
    if [[ "${INDEXING_TYPE}" == "object" ]]; then
        INDEXING_POLICY="$(jq -j -c '.indexingPolicy' <<< "${CONTAINER_JSON}")"
    elif [[ "${INDEXING_TYPE}" == "string" ]]; then
        INDEXING_POLICY="$(jq -j -r '.indexingPolicy' <<< "${CONTAINER_JSON}")"
    fi
    if [[ -n "${INDEXING_POLICY}" ]]; then
        args+=(--idx "${INDEXING_POLICY}")
    else
        INDEXING_MODE="$(jq -j -r '.indexingMode // empty' <<< "${CONTAINER_JSON}")"
        if [[ -n "${INDEXING_MODE}" ]]; then
            args+=(--idx "$(jq -j -cn --arg mode "${INDEXING_MODE}" \
                '{indexingMode: $mode, automatic: ($mode == "consistent")}')")
        fi
    fi

    log "Creating the Cosmos DB Container '${COSMOSDB_CONTAINER}' ..."
    printf '\n'
    az cosmosdb sql container create \
        --name "${COSMOSDB_CONTAINER}" \
        --database-name "${COSMOSDB_DATABASE}" \
        --account-name "${COSMOSDB_NAME}" \
        --resource-group "${COSMOSDB_RG}" \
        "${args[@]}" \
        --output none
    printf ' CREATED.'
    set_resource "${STATE_PATH}" "${COSMOSDB_CONTAINER}"
}

az_cosmosdb_container_create() {
    local key="${1}"
    local json="${2}"
    local COSMOSDB_NAME="${3}"
    local COSMOSDB_DATABASE="${4}"
    local COSMOSDB_RG="${5}"

    local COSMOSDB_CONTAINER
    COSMOSDB_CONTAINER="$(jq -j -r '.name // empty' <<< "${json}")"
    if [[ -z "${COSMOSDB_CONTAINER}" ]]; then
        COSMOSDB_CONTAINER="${key}"
    fi

    az_cosmosdb_container_ensure \
        ".app.${gAZ_STAGE}.cosmosdb.database.containers.${key}" \
        "${json}" \
        "${COSMOSDB_CONTAINER}" \
        "${COSMOSDB_NAME}" \
        "${COSMOSDB_DATABASE}" \
        "${COSMOSDB_RG}"

    # Create a lease container for change feed when "lease" is set.
    local LEASE_TYPE LEASE_NAME LEASE_JSON
    LEASE_TYPE="$(jq -j -r '.lease | type' <<< "${json}")"
    if [[ "${LEASE_TYPE}" == "string" ]]; then
        LEASE_NAME="$(jq -j -r '.lease' <<< "${json}")"
        LEASE_JSON="$(jq -j -cn --arg name "${LEASE_NAME}" \
            '{name: $name, partitionKeyPath: "/id"}')"
    elif [[ "${LEASE_TYPE}" == "object" ]]; then
        LEASE_NAME="$(jq -j -r --arg default "${key}-LEASE" '.lease.name // $default' <<< "${json}")"
        LEASE_JSON="$(jq -j -c --arg name "${LEASE_NAME}" \
            '.lease + {name: $name, partitionKeyPath: (.lease.partitionKeyPath // "/id")}' \
            <<< "${json}")"
    else
        return 0
    fi

    az_cosmosdb_container_ensure \
        ".app.${gAZ_STAGE}.cosmosdb.database.leases.${key}" \
        "${LEASE_JSON}" \
        "${LEASE_NAME}" \
        "${COSMOSDB_NAME}" \
        "${COSMOSDB_DATABASE}" \
        "${COSMOSDB_RG}"
}

az_cosmosdb_containers_ensure() {
    local COSMOSDB_NAME="${1}"

    local COSMOSDB_DATABASE CONTAINERS_PATH
    COSMOSDB_DATABASE="$(get_parameter_opt "cosmosdb.database.name")"
    CONTAINERS_PATH="$(az_cosmosdb_param_path "cosmosdb.database.containers")"

    foreach_parameter \
        "${CONTAINERS_PATH}" \
        az_cosmosdb_container_create \
        "${COSMOSDB_NAME}" \
        "${COSMOSDB_DATABASE}" \
        "${gAZ_RG}"
}

az_cosmosdb_create() {
    local COSMOSDB_NAME="${1}"

    log "Checking the Azure Cosmos DB '${COSMOSDB_NAME}' ..."
    if az cosmosdb show \
    --name "${COSMOSDB_NAME}" \
    --resource-group "${gAZ_RG}" \
    >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'

        az_resource_provider_register "Microsoft.DocumentDB"
        az_cosmosdb_account_create "${COSMOSDB_NAME}"
    fi

    az_cosmosdb_database_ensure "${COSMOSDB_NAME}"
    az_cosmosdb_containers_ensure "${COSMOSDB_NAME}"
}

az_cosmosdb_delete() {
    local COSMOSDB_NAME="${1}"
    log "Checking Cosmos DB: '${COSMOSDB_NAME}' ..."
    if az cosmosdb show \
        --name "${COSMOSDB_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting Cosmos DB: '${COSMOSDB_NAME}' ..."
        printf "\n"
        az cosmosdb delete \
            --name "${COSMOSDB_NAME}" \
            --resource-group "${gAZ_RG}" \
            --output none
        printf " DELETED."

        del_resource ".app.${gAZ_STAGE}.cosmosdb"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
