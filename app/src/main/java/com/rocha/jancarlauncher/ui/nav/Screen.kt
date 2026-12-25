package com.rocha.jancarlauncher.ui.nav

/**
 * [Off] = tela apagada pelo botão "Apagar tela" (preta, brilho mínimo; ver `power/ScreenOffPolicy`).
 * [Dash] = Painel de velocidade/RPM (ver `ui/dash`).
 * [Car] = foto do carro com luzes e portas, aberta pelo Painel (ver `ui/car3d`).
 * [Obd] = tela OBD com abas (conexão, sensores, viagens, falhas), aberta pela chave inglesa da Home e pelos Ajustes.
* [Wallpaper] = troca do papel de parede, aberta pelos Ajustes (ver `ui/wallpaper`).
 * [Settings] = Ajustes do launcher (tema, OBD, atualização, relatório de erros...), aberta pelo chip "Ajustes" da Home.
 */
enum class Screen { Welcome, Home, Drawer, Off, Dash, Car, Settings, Obd, Wallpaper }
