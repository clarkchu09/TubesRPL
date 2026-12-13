@echo off
setlocal
REM Reset database aplikasi: hapus, buat ulang, lalu isi schema dan seed.
REM Letakkan di folder db bersama 00_reset.sql, 01_schema.sql, 02_seed.sql.

set "PSQL=C:\Program Files\PostgreSQL\17\bin\psql.exe"
set "DBHOST=localhost"
set "DBPORT=5432"
set "DBUSER=postgres"
set "DBNAME=TubesRPL"

if not exist "%PSQL%" (
  echo psql.exe tidak ditemukan di: %PSQL%
  goto selesai
)

set /p PGPASSWORD=Password PostgreSQL untuk user %DBUSER%: 
cd /d "%~dp0"

echo.
echo [1/3] Hapus dan buat ulang database...
"%PSQL%" -h %DBHOST% -p %DBPORT% -U %DBUSER% -d postgres -v ON_ERROR_STOP=1 -f 00_reset.sql
if errorlevel 1 goto gagal

echo.
echo [2/3] Jalankan 01_schema.sql...
"%PSQL%" -h %DBHOST% -p %DBPORT% -U %DBUSER% -d %DBNAME% -v ON_ERROR_STOP=1 -f 01_schema.sql
if errorlevel 1 goto gagal

echo.
echo [3/3] Jalankan 02_seed.sql...
"%PSQL%" -h %DBHOST% -p %DBPORT% -U %DBUSER% -d %DBNAME% -v ON_ERROR_STOP=1 -f 02_seed.sql
if errorlevel 1 goto gagal

echo.
echo Selesai. Database %DBNAME% siap dipakai.
goto selesai

:gagal
echo.
echo GAGAL. Baca pesan error di atas.

:selesai
pause
