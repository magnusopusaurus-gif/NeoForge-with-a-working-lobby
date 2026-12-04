@echo off
title NeoForge Relay Server
cd /d %~dp0
echo Iniciando Servidor Relay de NeoForge en puerto 7777...
node server.js
pause
