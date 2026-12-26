# Standalone integration run. Independent of the developer's PostgreSQL instance.
param([string]$Bin = 'C:\Program Files\PostgreSQL\18\bin', [switch]$BrowserOnly)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..\..')
$root = Join-Path ([IO.Path]::GetTempPath()) ("mediconnect-test-" + [guid]::NewGuid())
$env:PGHOST = '127.0.0.1'
$env:PGUSER = 'postgres'
$env:PGDATABASE = 'postgres'
$env:PGPORT = '55492'
$env:PGPASSWORD = [guid]::NewGuid().ToString()
$env:PSQL = Join-Path $Bin 'psql.exe'
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://127.0.0.1:$($env:PGPORT)/postgres"
$env:SPRING_DATASOURCE_USERNAME = $env:PGUSER
$env:SPRING_DATASOURCE_PASSWORD = $env:PGPASSWORD
$env:MEDICONNECT_BACKEND = 'http://127.0.0.1:18081'
$env:CORS_ALLOWED_ORIGINS = 'http://127.0.0.1:15173'
$env:STORAGE_DIRECTORY = Join-Path $root 'documents'
$env:STORAGE_BUCKET = ''
$env:STUN_URL = ''
$env:TURN_URL = ''
$env:RESET_URL = ''
$env:JWT_SECRET = [Convert]::ToBase64String(([guid]::NewGuid().ToByteArray() + [guid]::NewGuid().ToByteArray()))
$env:STORAGE_ENCRYPTION_KEY = [Convert]::ToBase64String(([guid]::NewGuid().ToByteArray() + [guid]::NewGuid().ToByteArray()))
$started = $false
$server = $null
$instance = [guid]::NewGuid().ToString()
try {
    Set-Content -LiteralPath "$root.txt" -Value $env:PGPASSWORD -Encoding ascii
    & "$Bin\initdb.exe" -D $root -U postgres -A scram-sha-256 "--pwfile=$root.txt" -E UTF8 --locale=C | Out-Null
    if ($LASTEXITCODE) { throw 'Could not initialize temporary cluster' }
    Remove-Item -LiteralPath "$root.txt"
    & "$Bin\pg_ctl.exe" -D $root -o '-p 55492 -h 127.0.0.1' -l "$root\log.txt" -w start
    if ($LASTEXITCODE) { throw 'Could not start temporary PostgreSQL' }
    $started = $true
    New-Item -ItemType Directory -Force target | Out-Null
    $options = @('package','-Dmaven.jar.forceCreation=true')
    if ($BrowserOnly) { $options += '-DskipTests' }
    & .\mvnw.cmd @options | Tee-Object -FilePath target\integration-build.log | Select-String 'Tests run:|BUILD (FAILURE|SUCCESS)|^\[ERROR\]' | Select-Object -First 20
    if ($LASTEXITCODE) { throw 'Maven build failed. See target/integration-build.log.' }
    # Only the packaged test application uses the browser suite's loopback SMTP sink.
    $env:SPRING_MAIL_HOST = '127.0.0.1'
    $env:SPRING_MAIL_PORT = '12525'
    $env:RESET_URL = 'https://127.0.0.1:15173/reset-password'
    $env:RESET_FROM = 'test@example.test'
    $server = Start-Process -FilePath java -ArgumentList "-Dmediconnect.test.id=$instance",'-jar','target/mediconnect-0.0.1-SNAPSHOT.jar','--server.port=18081','--server.address=127.0.0.1' -WindowStyle Hidden -PassThru -RedirectStandardOutput target\integration-server.log -RedirectStandardError target\integration-error.log
    for ($i=0; $i -lt 120; $i++) {
        if ($server.HasExited) { throw 'Backend stopped. See target/integration-server.log.' }
        if (Select-String -Path target\integration-server.log -Pattern 'Started MediconnectApplication' -Quiet) { break }
        Start-Sleep -Seconds 1
    }
    if ($i -eq 120) { throw 'Backend startup timed out' }
    & node frontend/tests/workflow.mjs
    if ($LASTEXITCODE) { throw 'Browser workflow failed' }
} finally {
    # A Windows Java launcher may spawn a child JVM. Only close this test's own processes.
    if ($server) {
        Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object {
            $_.CommandLine -like "*-Dmediconnect.test.id=$instance *" -and $_.CommandLine -like '*--server.port=18081*'
        } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
        if (!$server.HasExited) { $server.Kill(); $server.WaitForExit() }
    }
    if ($started) { & "$Bin\pg_ctl.exe" -D $root -m fast -w stop }
    if (Test-Path -LiteralPath "$root.txt") { Remove-Item -LiteralPath "$root.txt" }
    $temp = [IO.Path]::GetFullPath([IO.Path]::GetTempPath())
    if ((Test-Path -LiteralPath $root) -and ([IO.Path]::GetDirectoryName([IO.Path]::GetFullPath($root)) -eq $temp.TrimEnd('\')) -and ((Split-Path $root -Leaf) -match '^mediconnect-test-[0-9a-f-]{36}$')) {
        Remove-Item -LiteralPath $root -Recurse -Force
    }
}
