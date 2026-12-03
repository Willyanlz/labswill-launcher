# LabsWill Launcher: share the audited cross-platform updater (Python 3 required).
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true,Position=0)][string]$TvHost,
    [string]$Repo='Willyanlz/labswill-launcher',
    [switch]$Force,[switch]$LauncherOnly,[switch]$InstallAddons
)
$ErrorActionPreference='Stop'
$updateArguments=@((Join-Path $PSScriptRoot 'update.py'),$TvHost,'--repo',$Repo)
if($Force){$updateArguments+='--force'}
if($LauncherOnly){$updateArguments+='--launcher-only'}
if($InstallAddons){$updateArguments+='--install-addons'}
& python @updateArguments
exit $LASTEXITCODE
