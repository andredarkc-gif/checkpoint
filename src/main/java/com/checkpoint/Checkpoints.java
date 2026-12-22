package com.checkpoint;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.FolderName;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Copia e guarda a pasta do mundo. */
public class Checkpoints {

    static final Logger LOG = LogManager.getLogger("checkpoint");

    static Path pastaDoMundo(MinecraftServer server) {
        return server.getWorldPath(FolderName.ROOT).toAbsolutePath().normalize();
    }

    static Path pastaDoBackup(Path mundo) {
        return FMLPaths.GAMEDIR.get().resolve("checkpoints").resolve(mundo.getFileName().toString());
    }

    static boolean existe(MinecraftServer server) {
        return Files.exists(pastaDoBackup(pastaDoMundo(server)).resolve("level.dat"));
    }

    static boolean salvar(MinecraftServer server) {
        try {
            // Grava no disco o estado atual (jogador, blocos, entidades, baús...)
            server.getPlayerList().saveAll();
            server.saveAllChunks(true, true, true);

            Path mundo = pastaDoMundo(server);
            Path destino = pastaDoBackup(mundo);
            Path temp = destino.resolveSibling(destino.getFileName() + ".tmp");

            // Copia para uma pasta temporária: se falhar, o backup anterior continua inteiro
            apagar(temp);
            copiar(mundo, temp);
            apagar(destino);
            Files.move(temp, destino);
            return true;
        } catch (Exception e) {
            LOG.error("Erro ao salvar o checkpoint", e);
            return false;
        }
    }

    static void copiar(Path origem, Path destino) throws IOException {
        Files.walkFileTree(origem, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) throws IOException {
                Files.createDirectories(destino.resolve(origem.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path arquivo, BasicFileAttributes a) throws IOException {
                // session.lock fica travado enquanto o mundo está aberto
                if (!arquivo.getFileName().toString().equals("session.lock")) {
                    Files.copy(arquivo, destino.resolve(origem.relativize(arquivo)),
                            StandardCopyOption.REPLACE_EXISTING);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    static void apagar(Path pasta) throws IOException {
        if (!Files.exists(pasta)) return;
        List<Path> itens;
        try (Stream<Path> s = Files.walk(pasta)) {
            itens = s.sorted(Comparator.reverseOrder()).collect(Collectors.toList());
        }
        for (Path p : itens) Files.delete(p);
    }
}
