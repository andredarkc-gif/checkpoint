package com.checkpoint;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.DirtMessageScreen;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.StringTextComponent;

import java.nio.file.Files;
import java.nio.file.Path;

/** Fecha o mundo, devolve a cópia salva e abre de novo. */
public class Restaurador {

    static void restaurar(MinecraftServer server) {
        Path mundo = Checkpoints.pastaDoMundo(server);
        Path backup = Checkpoints.pastaDoBackup(mundo);
        Minecraft mc = Minecraft.getInstance();

        // Precisa rodar na thread do cliente
        mc.execute(() -> {
            if (mc.level != null) mc.level.disconnect();
            // Só retorna depois que o servidor interno terminou de fechar
            mc.clearLevel(new DirtMessageScreen(new StringTextComponent("Voltando no tempo...")));

            Path antigo = mundo.resolveSibling(mundo.getFileName() + "_antes_da_morte");
            try {
                Checkpoints.apagar(antigo);
                Files.move(mundo, antigo);
                try {
                    Checkpoints.copiar(backup, mundo);
                } catch (Exception e) {
                    // Deu errado: devolve o mundo original
                    Checkpoints.apagar(mundo);
                    Files.move(antigo, mundo);
                    throw e;
                }
                Checkpoints.apagar(antigo);
            } catch (Exception e) {
                Checkpoints.LOG.error("Erro ao restaurar o checkpoint", e);
                mc.setScreen(new MainMenuScreen());
                return;
            }

            mc.loadLevel(mundo.getFileName().toString());
        });
    }
}
