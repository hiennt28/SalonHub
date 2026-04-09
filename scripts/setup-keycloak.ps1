param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$Realm = "master",
    [string]$AdminUsername = "admin",
    [string]$AdminPassword = "admin",
    [string]$ClientId = "salon-booking-client"
)

$ErrorActionPreference = "Stop"

function Get-AdminToken {
    $body = @{
        username = $AdminUsername
        password = $AdminPassword
        grant_type = "password"
        client_id = "admin-cli"
    }

    $response = Invoke-RestMethod `
        -Method Post `
        -Uri "$BaseUrl/realms/$Realm/protocol/openid-connect/token" `
        -Body $body `
        -ContentType "application/x-www-form-urlencoded"

    return $response.access_token
}

function Get-Headers([string]$Token) {
    return @{
        Authorization = "Bearer $Token"
    }
}

function Get-Client([string]$Token) {
    $clients = Invoke-RestMethod `
        -Method Get `
        -Uri "$BaseUrl/admin/realms/$Realm/clients?clientId=$ClientId" `
        -Headers (Get-Headers $Token)

    foreach ($client in $clients) {
        if ($client.clientId -eq $ClientId) {
            return $client
        }
    }

    return $null
}

function Ensure-Client([string]$Token) {
    $payload = @{
        clientId = $ClientId
        name = "Salon Booking Client"
        enabled = $true
        publicClient = $true
        standardFlowEnabled = $true
        directAccessGrantsEnabled = $true
        serviceAccountsEnabled = $false
        implicitFlowEnabled = $false
        frontchannelLogout = $true
        redirectUris = @(
            "http://localhost:3000/*",
            "http://localhost:3000/index.html",
            "http://localhost:5170/*",
            "http://localhost:5170/index.html"
        )
        webOrigins = @(
            "http://localhost:3000",
            "http://localhost:5170"
        )
        attributes = @{
            "pkce.code.challenge.method" = "S256"
        }
    } | ConvertTo-Json -Depth 6

    $client = Get-Client $Token
    if ($null -eq $client) {
        Invoke-RestMethod `
            -Method Post `
            -Uri "$BaseUrl/admin/realms/$Realm/clients" `
            -Headers (Get-Headers $Token) `
            -ContentType "application/json" `
            -Body $payload | Out-Null

        $client = Get-Client $Token
    } else {
        Invoke-RestMethod `
            -Method Put `
            -Uri "$BaseUrl/admin/realms/$Realm/clients/$($client.id)" `
            -Headers (Get-Headers $Token) `
            -ContentType "application/json" `
            -Body $payload | Out-Null

        $client = Get-Client $Token
    }

    if ($null -eq $client) {
        throw "Khong tao hoac cap nhat duoc client '$ClientId'."
    }

    return $client
}

function Ensure-ClientRole([string]$Token, [string]$ClientDbId, [string]$RoleName) {
    try {
        Invoke-RestMethod `
            -Method Get `
            -Uri "$BaseUrl/admin/realms/$Realm/clients/$ClientDbId/roles/$RoleName" `
            -Headers (Get-Headers $Token) | Out-Null
    } catch {
        $payload = @{
            name = $RoleName
        } | ConvertTo-Json

        Invoke-RestMethod `
            -Method Post `
            -Uri "$BaseUrl/admin/realms/$Realm/clients/$ClientDbId/roles" `
            -Headers (Get-Headers $Token) `
            -ContentType "application/json" `
            -Body $payload | Out-Null
    }
}

$token = Get-AdminToken
$client = Ensure-Client $token

@("ADMIN", "CUSTOMER", "SALON_OWNER") | ForEach-Object {
    Ensure-ClientRole $token $client.id $_
}

Write-Host "Keycloak da san sang cho du an."
Write-Host "Realm: $Realm"
Write-Host "Client ID: $($client.clientId)"
Write-Host "Internal Client ID: $($client.id)"
Write-Host "Redirect URIs: http://localhost:3000/*, http://localhost:5170/*"
Write-Host "Roles: ADMIN, CUSTOMER, SALON_OWNER"
Write-Host "Luu y: user-service hien tu tra internal client id, khong con can KEYCLOAK_CLIENT_DB_ID."
