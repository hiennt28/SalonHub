package com.example.config;

import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvEntry;

public class EnvLoader {

    public static void load() {
        Dotenv dotenv = Dotenv.configure()
            .ignoreIfMissing()
            .load();

        for (DotenvEntry entry : dotenv.entries()) {
            System.setProperty(entry.getKey(), entry.getValue());
        }
    }
}
