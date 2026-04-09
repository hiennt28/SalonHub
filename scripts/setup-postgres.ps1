param(
    [string]$ContainerName = "salon-postgres",
    [string]$PostgresUser = "postgres",
    [string]$PostgresPassword = "123456",
    [int]$HostPort = 5432,
    [string]$Image = "postgres:16-alpine"
)

$ErrorActionPreference = "Stop"

$databases = @(
    "UserServiceDB",
    "SalonServiceDB",
    "CategoryServiceDB",
    "ServiceOfferingServiceDB",
    "BookingServiceDB",
    "PaymentServiceDB",
    "NotificationServiceDB",
    "ReviewServiceDB"
)

$existing = docker ps -a --filter "name=^/${ContainerName}$" --format "{{.Names}}"

if (-not $existing) {
    Write-Host "Dang tao container PostgreSQL '$ContainerName'..."
    docker run -d `
        --name $ContainerName `
        -e POSTGRES_USER=$PostgresUser `
        -e POSTGRES_PASSWORD=$PostgresPassword `
        -p "${HostPort}:5432" `
        -v "${ContainerName}-data:/var/lib/postgresql/data" `
        $Image | Out-Null
} else {
    $running = docker ps --filter "name=^/${ContainerName}$" --format "{{.Names}}"
    if (-not $running) {
        Write-Host "Dang khoi dong lai container '$ContainerName'..."
        docker start $ContainerName | Out-Null
    } else {
        Write-Host "Container '$ContainerName' da dang chay."
    }
}

Write-Host "Cho PostgreSQL san sang..."
for ($i = 0; $i -lt 30; $i++) {
    $ready = docker exec $ContainerName pg_isready -U $PostgresUser 2>$null
    if ($LASTEXITCODE -eq 0) {
        break
    }
    Start-Sleep -Seconds 2
}

foreach ($db in $databases) {
    $exists = docker exec $ContainerName psql -U $PostgresUser -tAc "SELECT 1 FROM pg_database WHERE datname='${db}'"
    if ($exists -ne "1") {
        Write-Host "Tao database $db"
        $sql = @"
SELECT 'CREATE DATABASE "$db";'
WHERE NOT EXISTS (
    SELECT FROM pg_database WHERE datname = '$db'
)
\gexec
"@
        $sql | docker exec -i $ContainerName psql -U $PostgresUser | Out-Null
    } else {
        Write-Host "Database $db da ton tai"
    }
}

Write-Host ""
Write-Host "PostgreSQL da san sang."
Write-Host "Container: $ContainerName"
Write-Host "Host: localhost"
Write-Host "Port: $HostPort"
Write-Host "Username: $PostgresUser"
Write-Host "Password: $PostgresPassword"
Write-Host "Databases: $($databases -join ', ')"
