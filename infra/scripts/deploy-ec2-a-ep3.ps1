# Despliega BFF + ms-catalogo en EC2 A (EP3). Requiere JARs y env locales (gitignored).
#   .\infra\scripts\deploy-ec2-a-ep3.ps1 -PemPath "C:\ruta\mesatech-ep2.pem"
param(
    [Parameter(Mandatory = $true)]
    [string] $PemPath,
    [string] $HostIp = "184.196.102.98",
    [string] $User = "ubuntu"
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$JarCatalogo = Join-Path $RepoRoot "infra\out\ms-catalogo.jar"
$JarBff = Join-Path $RepoRoot "infra\out\bff.jar"
$EnvCatalogo = Join-Path $RepoRoot "infra\ec2\ms-catalogo.env"
$EnvBff = Join-Path $RepoRoot "infra\ec2\bff.env"

foreach ($p in @($PemPath, $EnvCatalogo, $EnvBff)) {
    if (-not (Test-Path $p)) { throw "Falta archivo: $p" }
}
if (-not (Test-Path $JarCatalogo) -or -not (Test-Path $JarBff)) {
    & (Join-Path $PSScriptRoot "build-jars.ps1")
}

$remote = "${User}@${HostIp}"
Write-Host ">>> EC2 A $remote — subiendo JARs y env ..."
ssh -i $PemPath -o StrictHostKeyChecking=accept-new $remote "mkdir -p ~/apps"

$files = @(
    @{ Local = $JarCatalogo; Remote = "~/apps/ms-catalogo.jar" },
    @{ Local = $JarBff; Remote = "~/apps/bff.jar" },
    @{ Local = $EnvCatalogo; Remote = "~/apps/ms-catalogo.env" },
    @{ Local = $EnvBff; Remote = "~/apps/bff.env" },
    @{ Local = (Join-Path $RepoRoot "infra\ec2\start-ms-catalogo.sh"); Remote = "~/apps/start-ms-catalogo.sh" },
    @{ Local = (Join-Path $RepoRoot "infra\ec2\start-bff.sh"); Remote = "~/apps/start-bff.sh" }
)
foreach ($f in $files) {
    scp -i $PemPath $f.Local "${remote}:$($f.Remote)"
}
ssh -i $PemPath $remote "chmod +x ~/apps/start-ms-catalogo.sh ~/apps/start-bff.sh"

Write-Host ">>> Arrancando ms-catalogo (8082) ..."
ssh -i $PemPath $remote "bash ~/apps/start-ms-catalogo.sh"

Write-Host ">>> Arrancando BFF (8080) ..."
ssh -i $PemPath $remote "bash ~/apps/start-bff.sh"

Write-Host @"

Listo. Verificar en el servidor:
  curl -s -o /dev/null -w 'catalogo %{http_code}\n' http://127.0.0.1:8082/v1/catalogo
  curl -s -o /dev/null -w 'bff public %{http_code}\n' http://127.0.0.1:8080/public/hola

Desde tu PC (Gateway):
  curl -s -o /dev/null -w 'gateway %{http_code}\n' https://v2khybjs2j.execute-api.us-east-1.amazonaws.com/public/hola

"@