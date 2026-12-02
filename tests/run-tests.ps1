$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$javaDirectory = 'C:\Program Files\Android\Android Studio\jbr\bin'
$outputDirectory = Join-Path $projectRoot 'build\catalog-tests'
$sourceDirectory = Join-Path $projectRoot 'app\src\main\java\com\fruitexplorer'

New-Item -ItemType Directory -Force $outputDirectory | Out-Null

& "$javaDirectory\javac.exe" -encoding UTF-8 --release 17 -d $outputDirectory `
    "$sourceDirectory\model\Fruit.java" `
    "$sourceDirectory\ui\FruitFilters.java" `
    "$PSScriptRoot\FruitFiltersTest.java"
if ($LASTEXITCODE -ne 0) { throw 'No se pudieron compilar las pruebas del catálogo.' }

& "$javaDirectory\java.exe" -cp $outputDirectory FruitFiltersTest
if ($LASTEXITCODE -ne 0) { throw 'Fallaron las pruebas del catálogo.' }
