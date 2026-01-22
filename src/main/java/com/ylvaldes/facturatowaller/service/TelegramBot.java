package com.ylvaldes.facturatowaller.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * @author YasmaniLedesmaValdez
 * @project telegram-reader
 * @package com.ylvaldes.telegram_reader.service
 * @created 22/4/2023
 * @implNote
 */
@Component
public class TelegramBot extends TelegramLongPollingBot {
    private final Logger logger = LoggerFactory.getLogger(getClass());

    @Autowired
    ProcesarURLService procesarDataService;
    @Value("${telegramBot.name}")
    private String botName;

    @Value("${telegramBot.token}")
    private String bottoken;

    @Value("${telegramBot.owner}")
    private String botOwnerId;

    @Override
    public void onUpdateReceived(Update update) {
        String messageTextReceived = update.getMessage().getText().trim().replaceAll("\\s+", "");
        String safeEncoded = messageTextReceived.replace("+", "%2B");

        logger.info("Mensaje recibido: {}", messageTextReceived);

        // Limpieza y decodificación segura
        String decodedUrl = "";
        try {
            decodedUrl = URLDecoder.decode(safeEncoded, StandardCharsets.UTF_8);
        } catch (Exception e) {
            logger.error("Error al decodificar la URL: {}", e.getMessage());
        }

        // Procesar los datos
        String respuesta = procesarDataService.procesarDatos(decodedUrl);

        long chatId = update.getMessage().getChatId();

        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText("Estamos procesando tu " + respuesta);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            logger.error("Error al enviar el mensaje", e);
        }
    }


    @Override
    public String getBotUsername() {
        return botName;
    }

    @Override
    public String getBotToken() {
        return bottoken;
    }
}
