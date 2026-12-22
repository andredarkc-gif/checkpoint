package com.checkpoint;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStartingEvent;

@Mod("checkpoint")
public class CheckpointMod {

    private static final int INTERVALO = 20 * 120;      // 2 minutos (20 ticks = 1 s)
    private static final int PRIMEIRO = 20 * 5;         // primeiro salvamento: 5 s após entrar

    private int contador;
    private boolean restaurando;

    public CheckpointMod() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void aoIniciar(FMLServerStartingEvent event) {
        contador = PRIMEIRO;
        restaurando = false;
    }

    @SubscribeEvent
    public void aoTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || restaurando) return;

        MinecraftServer server = net.minecraftforge.fml.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.isDedicatedServer()) return;
        if (server.getPlayerList().getPlayers().isEmpty()) return;
        if (--contador > 0) return;

        // Não salva se o jogador estiver morto
        for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
            if (p.isDeadOrDying()) {
                contador = 20;
                return;
            }
        }

        contador = INTERVALO;
        boolean ok = Checkpoints.salvar(server);
        avisar(server, ok ? "§aMomento salvo!" : "§cFalha ao salvar (veja o log).");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void aoMorrer(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof ServerPlayerEntity)) return;

        ServerPlayerEntity player = (ServerPlayerEntity) event.getEntityLiving();
        MinecraftServer server = player.getServer();
        if (server == null || server.isDedicatedServer()) return;

        // Sem salvamento ainda: morte normal
        if (!Checkpoints.existe(server)) return;

        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());

        if (!restaurando) {
            restaurando = true;
            Restaurador.restaurar(server);
        }
    }

    private static void avisar(MinecraftServer server, String texto) {
        for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
            p.displayClientMessage(new StringTextComponent(texto), true);
        }
    }
}
