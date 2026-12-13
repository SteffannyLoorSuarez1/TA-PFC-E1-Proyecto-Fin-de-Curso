$ErrorActionPreference = 'Stop'
$repoB3 = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $repoB3
$sesionB3 = Join-Path $repoB3 'data\b3-jordan-20261211-01'
foreach ($lineaB3 in (Get-Content -LiteralPath (Join-Path $sesionB3 'SHA256SUMS'))) {
    $partesB3 = $lineaB3 -split '  ',2
    $archivoHashB3 = Join-Path $sesionB3 $partesB3[1]
    $flujoHashB3 = [System.IO.File]::OpenRead($archivoHashB3)
    $algoritmoHashB3 = [System.Security.Cryptography.SHA256]::Create()
    try {
        $hashB3 = [BitConverter]::ToString($algoritmoHashB3.ComputeHash($flujoHashB3)).Replace('-', '')
    } finally {
        $algoritmoHashB3.Dispose()
        $flujoHashB3.Dispose()
    }
    if ($hashB3 -ne $partesB3[0]) { throw ('Hash diferente: '+$partesB3[1]) }
}
$resumenB3 = Get-Content -Raw -Encoding UTF8 -LiteralPath 'analysis\resultados-b3-jordan-20261211\resumen.json' | ConvertFrom-Json
$entornoB3 = Get-Content -Raw -Encoding UTF8 -LiteralPath (Join-Path $sesionB3 'entorno.json') | ConvertFrom-Json
Clear-Host
Write-Host 'PE-U2 | Resultados registrados de B3 | Jordan Loor'
Write-Host ('Usuario: {0} | Equipo: {1}' -f (whoami),$env:COMPUTERNAME)
Write-Host ('Consulta actual: {0} | Zona: {1}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'),[System.TimeZoneInfo]::Local.Id)
Write-Host ('Sesion: b3-jordan-20261211-01 | Inicio registrado UTC: {0}' -f $entornoB3.inicio_utc)
Write-Host 'Gateway -> Nginx 1.30.9 -> servicio-eventos | Locust 2.48.0'
Write-Host 'Seis CSV originales: SHA256 verificado | 500 solicitudes y 20 clientes por ejecucion'
Write-Host ''
Write-Host 'Replicas Rep. Solic. Clientes Media(ms) p95(ms) Solic/s Errores Destinos'
foreach ($rB3 in $resumenB3.ejecuciones) {
    $destinosB3 = @($rB3.upstreams.PSObject.Properties).Count
    Write-Host ('{0,8} {1,4} {2,6} {3,8} {4,9:N2} {5,7:N2} {6,7:N2} {7,7} {8,8}' -f $rB3.replicas,$rB3.repeticion,$rB3.solicitudes,$rB3.clientes,$rB3.media_ms,$rB3.p95_ms,$rB3.rps,$rB3.errores,$destinosB3)
}
Write-Host ''
Write-Host '3000 solicitudes | 0 errores | Tres repeticiones por escenario'
Write-Host ('Cambio rendimiento: {0:N2}% | Reduccion p95: {1:N2}%' -f $resumenB3.contraste.variacion_rps_pct,$resumenB3.contraste.reduccion_p95_pct)
Write-Host 'La hipotesis conjunta de mejora no se cumple en esta sesion.'
Write-Host 'Esta salida consulta registros existentes; no ejecuta otra medicion.'
