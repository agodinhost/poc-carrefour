# ---------------------------------------------------------------------------
# Keys: identical for every label, only the values differ.
# VALUES.
# ---------------------------------------------------------------------------
declare -A GREETINGS=(
    [dev]="Hello from Azure App Configuration (dev)"
    [hml]="Hello from Azure App Configuration (hml)"
    [prd]="Hello from Azure App Configuration (prd)"
)

declare -A RETRY_COUNTS=([dev]=2 [hml]=4 [prd]=6)

declare -A NEW_UI=([dev]=true [hml]=false [prd]=false)

set_key() {
    local key="${1}" value="${2}" label="${3}"
    # Note: the appconfig kv commands take the store name only; they have no
    # --resource-group option (Azure CLI 2.60+).
    az appconfig kv set \
        --name "${AZR_APPCONFIG}" \
        --key "${key}" \
        --value "${value}" \
        --label "${label}" \
        --yes \
        --output none
    echo "  [${label}] ${key} = ${value}"
}

for label in dev hml prd; do
    echo "Seeding label '${label}' into store '${AZR_APPCONFIG}'..."
    set_key "myapp/demo/greeting" "${GREETINGS[${label}]}" "${label}"
    set_key "myapp/demo/retry-count" "${RETRY_COUNTS[${label}]}" "${label}"
    set_key "myapp/demo/feature/new-ui" "${NEW_UI[${label}]}" "${label}"
    set_key "myapp/demo/feature/banner-text" "Banner from ${label}" "${label}"
done

# ---------------------------------------------------------------------------
# Done
# ---------------------------------------------------------------------------
echo
echo "Done. Start the app against this store with:"
echo
echo "  export AZURE_APPCONFIG_ENDPOINT=${ENDPOINT}"
echo "  ./gradlew bootRun --args='--spring.profiles.active=dev'"
echo
echo "Verify the keys with:"
echo
echo "  az appconfig kv list --name ${AZR_APPCONFIG} --all \\"
echo "    --query \"[].{key:key,label:label,value:value}\" --output table"
