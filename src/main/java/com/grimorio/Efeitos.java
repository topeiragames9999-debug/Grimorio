package com.grimorio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tudo o que as magias fazem (lado do servidor). */
@Mod.EventBusSubscriber(modid = Grimorio.ID)
public final class Efeitos {
    private static final String MARCA = "grimorio_congelado";

    /** Retorna false quando terminar. */
    private interface Tarefa { boolean tick(); }
    private record Congelado(Entity entidade, Vec3 velocidade, boolean semGravidade, long fim) {}

    private static final List<Tarefa> TAREFAS = new ArrayList<>();
    private static final List<Tarefa> NOVAS = new ArrayList<>();
    private static final Map<String, Long> RECARGAS = new HashMap<>();
    private static final Set<UUID> INFINITO = new HashSet<>();
    private static final Map<UUID, Congelado> CONGELADOS = new HashMap<>();
    private static final Map<BlockPos, ServerLevel> MUROS = new HashMap<>();
    private static long agora = 0;

    public static boolean infinitoLigado(ServerPlayer p) {
        return INFINITO.contains(p.getUUID());
    }

    /** Ticks que faltam para usar de novo. */
    public static int recarga(ServerPlayer p, String id) {
        return (int) Math.max(0, RECARGAS.getOrDefault(p.getUUID() + id, 0L) - agora);
    }

    public static void usar(ServerPlayer p, int slot) {
        if (!p.isAlive() || p.isSpectator() || !Magias.temGrimorioNaMao(p)) return;
        int indice = Magias.equipada(p, slot);
        if (indice < 0 || indice >= Receitas.TODAS.size()) return;
        String id = Receitas.TODAS.get(indice).id();
        if (!Magias.sabe(p, id)) return;
        int falta = recarga(p, id);
        if (falta > 0) {
            p.displayClientMessage(Component.translatable("msg.grimorio.recarga", (falta + 19) / 20), true);
            return;
        }
        ServerLevel nivel = p.serverLevel();
        int segundos = switch (id) {
            case "bola_agua" -> { bolaAgua(p, nivel); yield 1; }
            case "bola_fogo" -> { bolaFogo(p, nivel); yield 2; }
            case "muralha_terra" -> { muralha(p, nivel); yield 8; }
            case "cortina_vapor" -> { vapor(p, nivel); yield 10; }
            case "jato_fervente" -> { jato(p, nivel); yield 4; }
            case "relampago" -> { relampago(p, nivel); yield 4; }
            case "cura" -> { cura(p, nivel); yield 12; }
            case "explosao_nuclear" -> { nuclear(p, nivel); yield 60; }
            case "time_stop" -> { pararTempo(p, nivel); yield 45; }
            case "infinito" -> {
                if (!INFINITO.remove(p.getUUID())) INFINITO.add(p.getUUID());
                som(nivel, p.position(), SoundEvents.BEACON_ACTIVATE, 1.6F);
                yield 1;
            }
            default -> 1;
        };
        RECARGAS.put(p.getUUID() + id, agora + segundos * 20L);
        Rede.sincronizar(p);
    }

    private static void som(ServerLevel nivel, Vec3 pos, SoundEvent som, float tom) {
        nivel.playSound(null, pos.x, pos.y, pos.z, som, SoundSource.PLAYERS, 1.0F, tom);
    }

    private static void particulas(ServerLevel nivel, ParticleOptions tipo, Vec3 pos, int qtd, double raio, double vel) {
        nivel.sendParticles(tipo, pos.x, pos.y, pos.z, qtd, raio, raio, raio, vel);
    }

    private static List<LivingEntity> vivos(ServerLevel nivel, Vec3 centro, double raio, Entity menos) {
        return nivel.getEntitiesOfClass(LivingEntity.class, new AABB(centro, centro).inflate(raio),
                e -> e != menos && e.isAlive() && !e.isSpectator());
    }

    private interface Impacto { void em(Vec3 ponto, LivingEntity alvo); }

    /** Orbe feita de particulas que voa na direcao do olhar. */
    private static void orbe(ServerPlayer p, ServerLevel nivel, ParticleOptions rastro, ParticleOptions brilho,
            double velocidade, int vida, Impacto impacto) {
        Vec3 direcao = p.getLookAngle();
        Vec3[] pos = {p.getEyePosition().add(direcao)};
        int[] idade = {0};
        NOVAS.add(() -> {
            Vec3 de = pos[0];
            Vec3 ate = de.add(direcao.scale(velocidade));
            HitResult bloco = nivel.clip(new ClipContext(de, ate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (bloco.getType() != HitResult.Type.MISS) ate = bloco.getLocation();
            EntityHitResult alvo = ProjectileUtil.getEntityHitResult(nivel, p, de, ate,
                    new AABB(de, ate).inflate(1.0), e -> e != p && e instanceof LivingEntity && e.isAlive());
            if (alvo != null) {
                impacto.em(alvo.getEntity().position(), (LivingEntity) alvo.getEntity());
                return false;
            }
            particulas(nivel, rastro, ate, 14, 0.2, 0.02);
            particulas(nivel, brilho, ate, 4, 0.1, 0.01);
            pos[0] = ate;
            if (bloco.getType() != HitResult.Type.MISS || ++idade[0] > vida) {
                impacto.em(ate, null);
                return false;
            }
            return true;
        });
    }

    private static void bolaAgua(ServerPlayer p, ServerLevel nivel) {
        som(nivel, p.position(), SoundEvents.PLAYER_SPLASH, 1.4F);
        orbe(p, nivel, ParticleTypes.SPLASH, ParticleTypes.BUBBLE_POP, 1.4, 30, (ponto, alvo) -> {
            particulas(nivel, ParticleTypes.SPLASH, ponto, 200, 0.8, 0.3);
            for (LivingEntity e : vivos(nivel, ponto, 2.0, p)) {
                e.hurt(p.damageSources().indirectMagic(p, p), 8.0F);
                e.clearFire();
                e.knockback(1.2, p.getX() - e.getX(), p.getZ() - e.getZ());
            }
        });
    }

    private static void bolaFogo(ServerPlayer p, ServerLevel nivel) {
        som(nivel, p.position(), SoundEvents.BLAZE_SHOOT, 1.0F);
        orbe(p, nivel, ParticleTypes.FLAME, ParticleTypes.LAVA, 1.3, 40, (ponto, alvo) -> {
            for (LivingEntity e : vivos(nivel, ponto, 3.0, p)) {
                e.hurt(p.damageSources().indirectMagic(p, p), 10.0F);
                e.setSecondsOnFire(6);
            }
            nivel.explode(p, ponto.x, ponto.y, ponto.z, 2.5F, Config.DESTRUICAO.get(),
                    Config.DESTRUICAO.get() ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        });
    }

    private static void muralha(ServerPlayer p, ServerLevel nivel) {
        var frente = p.getDirection();
        var lado = frente.getClockWise();
        BlockPos base = p.blockPosition().relative(frente, 3);
        List<BlockPos> postos = new ArrayList<>();
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y < 4; y++) {
                BlockPos pos = base.relative(lado, x).above(y);
                BlockState estado = nivel.getBlockState(pos);
                if (estado.canBeReplaced() && estado.getFluidState().isEmpty()) {
                    nivel.setBlockAndUpdate(pos, Blocks.PACKED_MUD.defaultBlockState());
                    postos.add(pos);
                    MUROS.put(pos, nivel);
                    particulas(nivel, ParticleTypes.CLOUD, Vec3.atCenterOf(pos), 4, 0.4, 0.02);
                }
            }
        }
        som(nivel, p.position(), SoundEvents.ROOTED_DIRT_BREAK, 0.6F);
        long fim = agora + 300;
        NOVAS.add(() -> {
            if (agora < fim) return true;
            for (BlockPos pos : postos) desfazer(nivel, pos);
            return false;
        });
    }

    private static void desfazer(ServerLevel nivel, BlockPos pos) {
        if (MUROS.remove(pos) != null && nivel.getBlockState(pos).is(Blocks.PACKED_MUD)) {
            nivel.removeBlock(pos, false);
        }
    }

    private static void vapor(ServerPlayer p, ServerLevel nivel) {
        Vec3 centro = p.position().add(p.getLookAngle().multiply(5, 0, 5)).add(0, 1, 0);
        som(nivel, centro, SoundEvents.FIRE_EXTINGUISH, 0.7F);
        long fim = agora + 160;
        NOVAS.add(() -> {
            nivel.sendParticles(ParticleTypes.CLOUD, centro.x, centro.y, centro.z, 60, 2.5, 1.2, 2.5, 0.01);
            if (agora % 10 == 0) {
                for (LivingEntity e : vivos(nivel, centro, 4.0, p)) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                    if (e instanceof Mob mob) mob.setTarget(null);
                }
            }
            return agora < fim;
        });
    }

    private static void jato(ServerPlayer p, ServerLevel nivel) {
        som(nivel, p.position(), SoundEvents.GENERIC_SPLASH, 0.8F);
        long fim = agora + 30;
        NOVAS.add(() -> {
            if (!p.isAlive() || p.hasDisconnected()) return false;
            Vec3 olhos = p.getEyePosition().add(0, -0.2, 0);
            Vec3 direcao = p.getLookAngle();
            Set<LivingEntity> atingidos = new HashSet<>();
            for (double d = 1; d <= 14; d += 0.5) {
                Vec3 ponto = olhos.add(direcao.scale(d));
                if (!nivel.getBlockState(BlockPos.containing(ponto)).getCollisionShape(nivel, BlockPos.containing(ponto)).isEmpty()) break;
                particulas(nivel, ParticleTypes.FALLING_WATER, ponto, 4, 0.15, 0);
                particulas(nivel, ParticleTypes.CLOUD, ponto, 1, 0.1, 0.01);
                atingidos.addAll(vivos(nivel, ponto, 0.5, p));
            }
            for (LivingEntity e : atingidos) {
                e.hurt(p.damageSources().indirectMagic(p, p), 5.0F);
            }
            return agora < fim;
        });
    }

    private static void relampago(ServerPlayer p, ServerLevel nivel) {
        HitResult mira = p.pick(60, 1.0F, false);
        LightningBolt raio = EntityType.LIGHTNING_BOLT.create(nivel);
        if (raio == null) return;
        raio.moveTo(mira.getLocation());
        raio.setCause(p);
        raio.setVisualOnly(!Config.DESTRUICAO.get());
        nivel.addFreshEntity(raio);
        particulas(nivel, ParticleTypes.ELECTRIC_SPARK, mira.getLocation(), 80, 1.0, 0.5);
        for (LivingEntity e : vivos(nivel, mira.getLocation(), 3.0, p)) {
            e.hurt(p.damageSources().indirectMagic(p, p), 14.0F);
        }
    }

    private static void cura(ServerPlayer p, ServerLevel nivel) {
        p.heal(12.0F);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        particulas(nivel, ParticleTypes.HEART, p.position().add(0, 1.2, 0), 15, 0.6, 0.1);
        particulas(nivel, ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 1, 0), 40, 0.8, 0.1);
        som(nivel, p.position(), SoundEvents.PLAYER_LEVELUP, 1.5F);
    }

    private static void nuclear(ServerPlayer p, ServerLevel nivel) {
        som(nivel, p.position(), SoundEvents.WITHER_SHOOT, 0.5F);
        orbe(p, nivel, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.END_ROD, 0.9, 80, (ponto, alvo) -> {
            nivel.explode(p, ponto.x, ponto.y, ponto.z, 14.0F, Config.DESTRUICAO.get(),
                    Config.DESTRUICAO.get() ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
            for (LivingEntity e : vivos(nivel, ponto, 20.0, p)) {
                e.hurt(p.damageSources().indirectMagic(p, p), 60.0F);
                e.setSecondsOnFire(10);
            }
            // cogumelo
            for (int y = 0; y < 18; y += 2) {
                particulas(nivel, ParticleTypes.LARGE_SMOKE, ponto.add(0, y, 0), 60, 1.2, 0.05);
                particulas(nivel, ParticleTypes.FLAME, ponto.add(0, y, 0), 30, 1.0, 0.05);
            }
            particulas(nivel, ParticleTypes.EXPLOSION_EMITTER, ponto.add(0, 16, 0), 8, 4.0, 0);
            particulas(nivel, ParticleTypes.CAMPFIRE_COSY_SMOKE, ponto.add(0, 18, 0), 300, 5.0, 0.03);
        });
    }

    private static void pararTempo(ServerPlayer p, ServerLevel nivel) {
        som(nivel, p.position(), SoundEvents.BELL_RESONATE, 0.5F);
        Vec3 centro = p.position();
        long fim = agora + 120;
        NOVAS.add(() -> {
            for (Entity e : nivel.getEntities(p, new AABB(centro, centro).inflate(24))) {
                if (!(e instanceof Mob) && !(e instanceof Projectile)) {
                    if (e instanceof ServerPlayer outro) {
                        outro.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 9));
                    }
                    continue;
                }
                CONGELADOS.computeIfAbsent(e.getUUID(), u -> {
                    Congelado c = new Congelado(e, e.getDeltaMovement(), e.isNoGravity(), fim);
                    if (e instanceof Mob mob && !mob.isNoAi()) {
                        mob.getPersistentData().putBoolean(MARCA, true);
                        mob.setNoAi(true);
                    }
                    e.setNoGravity(true);
                    return c;
                });
            }
            if (agora % 5 == 0) particulas(nivel, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 30, 6.0, 0);
            return agora < fim;
        });
    }

    private static void soltar(Congelado c) {
        Entity e = c.entidade();
        e.setNoGravity(c.semGravidade());
        e.setDeltaMovement(c.velocidade());
        e.hurtMarked = true;
        liberarIA(e);
    }

    private static void liberarIA(Entity e) {
        if (e instanceof Mob mob && mob.getPersistentData().getBoolean(MARCA)) {
            mob.setNoAi(false);
            mob.getPersistentData().remove(MARCA);
        }
    }

    private static void barreira(ServerPlayer p) {
        ServerLevel nivel = p.serverLevel();
        Vec3 meio = p.position().add(0, 1, 0);
        for (Entity e : nivel.getEntities(p, p.getBoundingBox().inflate(4))) {
            if (e instanceof Projectile) {
                e.setDeltaMovement(e.getDeltaMovement().scale(0.2));
                e.hurtMarked = true;
            } else if (e instanceof Mob) {
                e.setDeltaMovement(e.position().subtract(p.position()).normalize().scale(0.15));
                e.hurtMarked = true;
            }
        }
        if (agora % 4 == 0) particulas(nivel, ParticleTypes.REVERSE_PORTAL, meio, 12, 1.2, 0.02);
    }

    @SubscribeEvent
    public static void aoTick(TickEvent.ServerTickEvent evento) {
        if (evento.phase != TickEvent.Phase.END) return;
        agora++;
        TAREFAS.addAll(NOVAS);
        NOVAS.clear();
        TAREFAS.removeIf(t -> !t.tick());
        for (Iterator<Congelado> i = CONGELADOS.values().iterator(); i.hasNext();) {
            Congelado c = i.next();
            if (agora >= c.fim() || !c.entidade().isAlive()) {
                soltar(c);
                i.remove();
            } else {
                c.entidade().setDeltaMovement(Vec3.ZERO);
                c.entidade().hurtMarked = true;
            }
        }
        for (ServerPlayer p : evento.getServer().getPlayerList().getPlayers()) {
            if (!INFINITO.contains(p.getUUID())) continue;
            if (!p.isAlive()) {
                INFINITO.remove(p.getUUID());
                Rede.sincronizar(p);
            } else {
                barreira(p);
            }
        }
    }

    @SubscribeEvent
    public static void aoSerAtacado(LivingAttackEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer p && INFINITO.contains(p.getUUID())
                && !evento.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            evento.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void aoEntrar(PlayerEvent.PlayerLoggedInEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer p) Rede.sincronizar(p);
    }

    @SubscribeEvent
    public static void aoRenascer(PlayerEvent.PlayerRespawnEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer p) Rede.sincronizar(p);
    }

    @SubscribeEvent
    public static void aoMudarDimensao(PlayerEvent.PlayerChangedDimensionEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer p) Rede.sincronizar(p);
    }

    /** Se o jogo fechou durante o Time Stop, devolve a IA quando o mob voltar. */
    @SubscribeEvent
    public static void aoCarregar(EntityJoinLevelEvent evento) {
        if (!evento.getLevel().isClientSide() && !CONGELADOS.containsKey(evento.getEntity().getUUID())) {
            liberarIA(evento.getEntity());
        }
    }

    @SubscribeEvent
    public static void aoFechar(ServerStoppingEvent evento) {
        CONGELADOS.values().forEach(Efeitos::soltar);
        CONGELADOS.clear();
        new ArrayList<>(MUROS.entrySet()).forEach(m -> desfazer(m.getValue(), m.getKey()));
        TAREFAS.clear();
        NOVAS.clear();
        RECARGAS.clear();
        INFINITO.clear();
        agora = 0;
    }
}
