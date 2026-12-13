param(
    [Parameter(Mandatory)][long]$RunId,
    [Parameter(Mandatory)][string]$ApkSignerJar,
    [Parameter(Mandatory)][string]$OutputDirectory,
    [switch]$Publish
)

$ErrorActionPreference = 'Stop'
$repository = 'ViVaLaDaniel/yd-home'
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$signer = (Resolve-Path -LiteralPath $ApkSignerJar).Path
$signing = Join-Path $env:LOCALAPPDATA 'YDHome/Signing'
$key = Join-Path $signing 'github-release.p12'
$password = Join-Path $signing 'github-release-password.dpapi'
if (!(Test-Path -LiteralPath $key -PathType Leaf) -or !(Test-Path -LiteralPath $password -PathType Leaf)) {
    throw 'The existing Y&D Home GitHub release key is required.'
}

$infoJson = & gh run view $RunId --repo $repository --json conclusion,headSha,headBranch,workflowName
if ($LASTEXITCODE -ne 0) { throw 'Could not verify the build run.' }
$info = $infoJson | ConvertFrom-Json
if ($info.conclusion -ne 'success' -or $info.headBranch -ne 'main' -or $info.workflowName -ne 'ci') {
    throw 'Select a successful main-branch CI run.'
}
$sha = $info.headSha
$gradle = & git -C $root show "${sha}:app/build.gradle.kts"
if ($LASTEXITCODE -ne 0) { throw 'The CI commit is unavailable in this checkout.' }
$match = [regex]::Match(($gradle -join "`n"), '(?m)^\s*versionName = "(\d+\.\d+\.\d+)"$')
if (!$match.Success) { throw 'Could not read the version of the CI build.' }
$version = $match.Groups[1].Value
$tag = "v$version"
$name = "yd-home-$version.apk"

New-Item -ItemType Directory -Force -Path $OutputDirectory | Out-Null
$out = Join-Path (Resolve-Path -LiteralPath $OutputDirectory).Path $name
if (Test-Path -LiteralPath $out) { throw "APK already exists: $out" }
if ($Publish) {
    $changeLog = & git -C $root show "${sha}:CHANGELOG.md"
    if ($LASTEXITCODE -ne 0) { throw 'Could not read release notes.' }
    $section = [regex]::Match(($changeLog -join "`n"), '(?ms)^## ' + [regex]::Escape($version) + '(?=\s)[^\n]*\n(.*?)(?=^## |\z)')
    if (!$section.Success) { throw "Release notes are missing for $version." }
}
$stage = Join-Path ([IO.Path]::GetTempPath()) ("yd-home-release-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $stage | Out-Null
try {
    & gh run download $RunId --repo $repository --name yd-home-github-unsigned --dir $stage
    if ($LASTEXITCODE -ne 0) { throw 'Could not download the unsigned APK.' }
    $unsigned = @(Get-ChildItem -LiteralPath $stage -File -Filter '*-unsigned.apk')
    if ($unsigned.Count -ne 1) { throw 'Expected exactly one unsigned APK in the CI artifact.' }

    $securePassword = (Get-Content -LiteralPath $password -Raw).Trim() | ConvertTo-SecureString
    $env:YDHOME_RELEASE_PASSWORD = [Net.NetworkCredential]::new('', $securePassword).Password
    try {
        & java -jar $signer sign --ks $key --ks-key-alias yd-home --ks-pass env:YDHOME_RELEASE_PASSWORD --key-pass env:YDHOME_RELEASE_PASSWORD --v4-signing-enabled false --out $out $unsigned[0].FullName
        if ($LASTEXITCODE -ne 0) { throw 'APK signing failed.' }
    } finally {
        Remove-Item Env:YDHOME_RELEASE_PASSWORD -ErrorAction SilentlyContinue
    }
    & java -jar $signer verify --print-certs $out
    if ($LASTEXITCODE -ne 0) { throw 'Signed APK failed Android signature verification.' }

    $hash = (Get-FileHash -LiteralPath $out -Algorithm SHA256).Hash.ToLowerInvariant()
    "SHA-256 $hash"
    if ($Publish) {
        $notes = Join-Path $stage 'RELEASE.md'
        $checksums = Join-Path $stage 'SHA256SUMS'
        [IO.File]::WriteAllText($notes, ($section.Groups[1].Value.Trim() + "`n`nAPK SHA-256 $hash`n"), [Text.UTF8Encoding]::new($false))
        [IO.File]::WriteAllText($checksums, "$hash  $name`n", [Text.UTF8Encoding]::new($false))
        & gh release create $tag $out $checksums --repo $repository --target $sha --title "Y&D Home $version" --notes-file $notes
        if ($LASTEXITCODE -ne 0) { throw 'GitHub did not publish the release.' }
    }
} finally {
    $resolvedStage = (Resolve-Path -LiteralPath $stage).Path
    if ($resolvedStage -eq $stage -and (Split-Path -Parent $resolvedStage) -eq (Resolve-Path -LiteralPath ([IO.Path]::GetTempPath())).Path.TrimEnd('\')) {
        Get-ChildItem -LiteralPath $resolvedStage -File | Remove-Item
        Remove-Item -LiteralPath $resolvedStage
    }
}
