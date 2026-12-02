param(
    [string]$ConfigPath = (Join-Path $PSScriptRoot "agent.env"),
    [string]$JsonFile = ""
)

$ErrorActionPreference = "Stop"

function Write-Log([string]$Message) {
    $line = "{0} {1}" -f (Get-Date -Format "yyyy-MM-dd HH:mm:ss"), $Message
    Add-Content -Path (Join-Path $PSScriptRoot "speedtest-agent.log") -Value $line
    Write-Host $line
}

function Import-AgentEnv([string]$Path) {
    if (-not (Test-Path $Path)) {
        return
    }
    Get-Content -Path $Path | ForEach-Object {
        $line = $_.Trim()
        if ($line -eq "" -or $line.StartsWith("#")) {
            return
        }
        $parts = $line.Split("=", 2)
        if ($parts.Length -ne 2) {
            return
        }
        $name = $parts[0].Trim()
        $value = $parts[1].Trim()
        if ([string]::IsNullOrEmpty([Environment]::GetEnvironmentVariable($name))) {
            Set-Item -Path "Env:$name" -Value $value
        }
    }
}

function Get-JsonPayload {
    if ($JsonFile -ne "") {
        return Get-Content -Raw -Path $JsonFile
    }
    $bin = if ($env:SPEEDTEST_BIN) { $env:SPEEDTEST_BIN } else { "speedtest" }
    $output = & $bin --accept-license --accept-gdpr --format=json 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "speedtest failed: $output"
    }
    $text = ($output | Out-String)
    $start = $text.IndexOf("{")
    $end = $text.LastIndexOf("}")
    if ($start -lt 0 -or $end -le $start) {
        throw "speedtest did not return JSON. Install Ookla Speedtest CLI and confirm it is on PATH."
    }
    return $text.Substring($start, $end - $start + 1)
}

try {
    Import-AgentEnv $ConfigPath
    if ([string]::IsNullOrWhiteSpace($env:BASE_URL) -or [string]::IsNullOrWhiteSpace($env:AGENT_KEY)) {
        throw "BASE_URL and AGENT_KEY are required in agent.env or the environment."
    }
    $base = $env:BASE_URL.TrimEnd("/")
    $uri = "$base/api/ingest/reports"
    $json = Get-JsonPayload
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
    $response = Invoke-WebRequest -Method Post -Uri $uri -Headers @{ "X-Agent-Key" = $env:AGENT_KEY.Trim() } -ContentType "application/json; charset=utf-8" -Body $bytes -UseBasicParsing
    Write-Log ("Posted speed test. HTTP " + [int]$response.StatusCode)
}
catch {
    $detail = $_.Exception.Message
    if ($_.ErrorDetails -and $_.ErrorDetails.Message) {
        $detail = $_.ErrorDetails.Message
    }
    Write-Log $detail
    exit 1
}
