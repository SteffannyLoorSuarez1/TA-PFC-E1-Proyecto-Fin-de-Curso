param(
    [ValidateSet('Validacion', 'Gateway')]
    [string]$Prueba = 'Validacion'
)
$ErrorActionPreference = 'Stop'
$proyectoE2 = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
Set-Location -LiteralPath $proyectoE2
Clear-Host
Write-Host 'TA-PFC-E2 - Grupo ALL - comprobacion local' -ForegroundColor Cyan
Write-Host ('Usuario Windows: ' + [Environment]::UserName)
Write-Host ('Equipo: ' + [Environment]::MachineName)
Write-Host ('Autor Git configurado: ' + (git config user.name))
Write-Host ('Fecha y hora: ' + (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'))
Write-Host ('Prueba: ' + $Prueba)
Write-Host ''
if ($Prueba -eq 'Validacion') {
    Write-Host 'Comando ejecutado: npx --yes @redocly/cli@2.87.0 lint api/openapi.yaml'
    & npx.cmd --yes '@redocly/cli@2.87.0' lint api/openapi.yaml
    if ($LASTEXITCODE -ne 0) { throw 'El contrato no paso la validacion.' }
    Write-Host ''
    Write-Host ('Usuario: ' + [Environment]::UserName + ' | Equipo: ' + [Environment]::MachineName + ' | Git: ' + (git config user.name))
    Write-Host ('Fin: ' + (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'))
    Write-Host 'Validacion terminada. Las advertencias no equivalen a errores.' -ForegroundColor Green
    return
}
Write-Host 'Se usan una cuenta ficticia y credenciales temporales en memoria.'
Write-Host 'Los tokens y la clave no se imprimen.'
$identificadorE2 = [Guid]::NewGuid().ToString('N').Substring(0, 10)
$correoE2 = 'captura-' + $identificadorE2 + '@example.com'
$claveE2 = [Guid]::NewGuid().ToString('N')
$cedulaE2 = '09' + (Get-Random -Minimum 10000000 -Maximum 99999999)
$datosRegistroE2 = @{ cedula=$cedulaE2; nombres='Prueba E2'; apellidos='Datos ficticios'; correo=$correoE2; clave=$claveE2 } | ConvertTo-Json
$usuarioE2 = Invoke-RestMethod -Method Post -Uri 'http://localhost:8000/api/v1/auth/registro' -ContentType 'application/json' -Body $datosRegistroE2
$datosLoginE2 = @{ correo=$correoE2; clave=$claveE2 } | ConvertTo-Json
$sesionE2 = Invoke-RestMethod -Method Post -Uri 'http://localhost:8000/api/v1/auth/login' -ContentType 'application/json' -Body $datosLoginE2
$cabecerasE2 = @{ Authorization = ('Bearer ' + $sesionE2.tokenAcceso) }
Write-Host ''
Write-Host 'Comando: Invoke-WebRequest -Uri http://localhost:8000/api/consultas/evento/101 -Headers $cabecerasE2 -UseBasicParsing'
$respuestaE2 = Invoke-WebRequest -Uri 'http://localhost:8000/api/consultas/evento/101' -Headers $cabecerasE2 -UseBasicParsing
Write-Host ('HTTP observado: ' + [int]$respuestaE2.StatusCode) -ForegroundColor Green
Write-Host ('Content-Type: ' + $respuestaE2.Headers['Content-Type'])
$respuestaE2.Content | ConvertFrom-Json | ConvertTo-Json
if ([int]$respuestaE2.StatusCode -ne 200) { throw 'No se obtuvo el 200 esperado.' }
Write-Host ('Fin: ' + (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'))
Write-Host ''
Write-Host 'Captura la ventana completa con usuario, equipo, fecha, comando y respuesta visibles.'
