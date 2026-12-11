param([switch]$Ensayo)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$repoPeU2 = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $repoPeU2
$instante = Get-Date -Format 'yyyyMMdd-HHmmss'
if ($Ensayo) {
    $destino = Join-Path $repoPeU2 ".ensayos\jwt-validacion-$instante"
} else {
    $destino = Join-Path $repoPeU2 "evidencias\pe-u2\jwt-$(Get-Date -Format 'yyyyMMdd')\captura-jwt-$instante"
}
New-Item -ItemType Directory -Path $destino -ErrorAction Stop | Out-Null
$cliente = New-Object System.Net.Http.HttpClient
$cliente.Timeout = [TimeSpan]::FromSeconds(30)
$base = 'http://127.0.0.1:18000'
$registros = New-Object System.Collections.Generic.List[object]
function Solicitud([string]$metodo, [string]$ruta, [string]$cuerpo, [string]$token) {
    $peticion = New-Object System.Net.Http.HttpRequestMessage
    $peticion.Method = New-Object System.Net.Http.HttpMethod($metodo)
    $peticion.RequestUri = [Uri]($base + $ruta)
    if ($cuerpo) { $peticion.Content = New-Object System.Net.Http.StringContent($cuerpo, [Text.Encoding]::UTF8, 'application/json') }
    if ($token) { [void]$peticion.Headers.TryAddWithoutValidation('Authorization', ('Bearer ' + $token)) }
    try {
        $respuesta = $cliente.SendAsync($peticion).GetAwaiter().GetResult()
        try {
            $contenido = $respuesta.Content.ReadAsStringAsync().GetAwaiter().GetResult()
            return [pscustomobject]@{Estado=[int]$respuesta.StatusCode; Contenido=$contenido; Tipo=[string]$respuesta.Content.Headers.ContentType}
        } finally { $respuesta.Dispose() }
    } finally { $peticion.Dispose() }
}
Start-Transcript -LiteralPath (Join-Path $destino 'http.log') | Out-Null
try {
    try { Clear-Host } catch {}
    Write-Host 'PE-U2 | JWT firmado y permisos | Jordan Loor'
    Write-Host ('Usuario: {0} | Equipo: {1}' -f (whoami), $env:COMPUTERNAME)
    Write-Host ('Fecha y hora: {0} | Zona: {1}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'), (Get-TimeZone).Id)
    Write-Host ('Gateway: {0} | Cuenta sintetica ASISTENTE | Tokens ocultos' -f $base)
    Write-Host ''
    $sufijo = [Guid]::NewGuid().ToString('N')
    $correo = "peu2.jwt.$sufijo@example.invalid"
    $clave = [Guid]::NewGuid().ToString('N')
    $cedula = ([DateTime]::UtcNow.Ticks % 10000000000).ToString('0000000000')
    $registro = @{cedula=$cedula; nombres='Prueba PEU2'; apellidos='JWT sintetico'; correo=$correo; clave=$clave} | ConvertTo-Json -Compress
    $alta = Solicitud 'POST' '/api/v1/auth/registro' $registro ''
    Write-Host ('Cuenta sintetica: HTTP {0} | Esperado 201' -f $alta.Estado)
    if ($alta.Estado -ne 201) { throw 'No se pudo registrar la cuenta sintetica; no se guarda ninguna clave.' }
    $usuario = $alta.Contenido | ConvertFrom-Json
    if ($usuario.rol -ne 'ASISTENTE') { throw 'Rol de prueba diferente al esperado.' }
    $loginCuerpo = @{correo=$correo; clave=$clave} | ConvertTo-Json -Compress
    $login = Solicitud 'POST' '/api/v1/auth/login' $loginCuerpo ''
    Write-Host ('Login del servicio-usuarios: HTTP {0} | Esperado 200' -f $login.Estado)
    if ($login.Estado -ne 200) { throw 'No se pudo obtener el JWT por login.' }
    $token = ($login.Contenido | ConvertFrom-Json).tokenAcceso
    if (-not $token) { throw 'El login no devolvio tokenAcceso.' }
    Write-Host 'JWT de acceso recibido por login; contenido y clave no se imprimen.'
    Write-Host ''
    $partes = $token.Split('.')
    $primero = if ($partes[2].StartsWith('A')) { 'B' } else { 'A' }
    $alterado = $partes[0] + '.' + $partes[1] + '.' + $primero + $partes[2].Substring(1)
    $casos = @(
        @{Nombre='Sin token'; Token=''; Esperado=401},
        @{Nombre='JWT valido de ASISTENTE'; Token=$token; Esperado=403},
        @{Nombre='JWT con firma alterada'; Token=$alterado; Esperado=401}
    )
    foreach ($caso in $casos) {
        $respuesta = Solicitud 'POST' '/api/v1/borradores' '{}' $caso.Token
        Write-Host ('POST /api/v1/borradores | {0}' -f $caso.Nombre)
        Write-Host ('HTTP {0} | Esperado {1} | {2}' -f $respuesta.Estado, $caso.Esperado, $respuesta.Tipo)
        $vista = $respuesta.Contenido | ConvertFrom-Json | ConvertTo-Json -Compress
        Write-Host $vista
        Write-Host ''
        $registros.Add([pscustomobject]@{instante_utc=[DateTime]::UtcNow.ToString('o'); caso=$caso.Nombre; metodo='POST'; ruta='/api/v1/borradores'; esperado=$caso.Esperado; estado_http=$respuesta.Estado; content_type=$respuesta.Tipo; respuesta=$respuesta.Contenido})
        $registros | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath (Join-Path $destino 'resultados.json') -Encoding UTF8
        if ($respuesta.Estado -ne $caso.Esperado) { throw 'El estado HTTP no coincide; conservar este registro para diagnostico.' }
    }
    $registros | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath (Join-Path $destino 'resultados.json') -Encoding UTF8
    Write-Host ('Final: {0}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'))
    Write-Host ('Evidencia: {0}' -f $destino)
    Write-Host 'Comprobacion terminada. La salida queda visible para tomar la captura.'
} finally {
    $token = $null; $alterado = $null; $clave = $null; $login = $null; $loginCuerpo = $null; $registro = $null
    $cliente.Dispose()
    Stop-Transcript | Out-Null
}
