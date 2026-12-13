package dev.abyssal.relics.fabric;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Iterator;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.chat.Component;

/** Fabric 26.3 implementation of the relics: no commands required. */
public final class AbyssalRelicsFabric implements ModInitializer {
    public static final String MOD_ID = "abyssal_relics";

    public static final Item STORM_CORE = core("storm_core");
    public static final Item FROST_CORE = core("frost_core");
    public static final Item EMBER_CORE = core("ember_core");
    public static final Item TIDE_CORE = core("tide_core");
    public static final Item EARTH_CORE = core("earth_core");
    public static final Item VOID_CORE = core("void_core");

    public static final Item STORMCALLER = relic("stormcaller", "diamond_sword", 4, 8, 8);
    public static final Item FROSTBITE = relic("frostbite", "netherite_axe", 3, 6, 10);
    public static final Item EMBERFALL = relic("emberfall", "bow", 2, 9, 4);
    public static final Item TIDEBREAKER = relic("tidebreaker", "trident", 4, 7, 9);
    public static final Item EARTHSHATTER = relic("earthshatter", "mace", 5, 10, 12);
    public static final Item VOIDWALKER = relic("voidwalker", "netherite_sword", 4, 8, 8);
    public static final Item ABYSSAL_ARCHON = relic("abyssal_archon", "netherite_sword", 14, 24, 24);
    private static final Map<UUID, Integer> SUMMONED_GRAVEBORN = new HashMap<>();

    @Override
    public void onInitialize() {
        registerBossDrops();
        registerSummonCleanup();
    }

    private static Item core(String path) {
        Identifier id = id(path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item.Properties properties = new Item.Properties().setId(key)
            .component(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(MOD_ID, path));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties));
    }

    private static Item relic(String path, String vanillaModel, double damage, int abilityDamage, int cooldownSeconds) {
        Identifier id = id(path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        RelicAbility ability = RelicAbility.forId(path);
        ItemAttributeModifiers modifiers = ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(id(path + "_damage"), damage, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,
                new AttributeModifier(id(path + "_speed"), -2.4, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND)
            .build();
        Item.Properties properties = new Item.Properties().setId(key)
            .component(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(MOD_ID, path))
            .component(DataComponents.ATTRIBUTE_MODIFIERS, modifiers)
            .component(DataComponents.ITEM_NAME, Component.translatable("item." + MOD_ID + "." + path))
            .component(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("✦ ABYSSAL RELIC").withStyle(style -> style.withColor(0x6035A8)),
                Component.literal(abilityName(ability)).withStyle(style -> style.withColor(0xD59AFF)),
                Component.literal(abilityHint(ability)).withStyle(style -> style.withColor(0xB5B5B5)),
                Component.literal(path.equals("abyssal_archon")
                    ? "Shift + right-click to unleash Eclipse of Creation"
                    : "Right-click to unleash its power").withStyle(style -> style.withColor(0x777777))
            )))
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return Registry.register(BuiltInRegistries.ITEM, key,
            new RelicWeaponItem(properties, ability, abilityDamage, cooldownSeconds));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static String abilityName(RelicAbility ability) {
        return switch (ability) {
            case STORM -> "Tempest Break";
            case FROST -> "Glacial Prison";
            case EMBER -> "Solar Volley";
            case TIDE -> "Riptide Rupture";
            case EARTH -> "Seismic Verdict";
            case VOID -> "Umbral Step";
            case ARCHON -> "Eclipse of Creation";
        };
    }

    private static String abilityHint(RelicAbility ability) {
        return switch (ability) {
            case STORM -> "Dash forward and lightning-mark a foe.";
            case FROST -> "Freeze enemies in a glacial nova.";
            case EMBER -> "Sear a distant target with a star-flame.";
            case TIDE -> "Blast a wave forward and launch foes.";
            case EARTH -> "Crush nearby foes with a seismic slam.";
            case VOID -> "Phase a short distance through the void.";
            case ARCHON -> "+14 attack damage, wither, and lifesteal.";
        };
    }

    private void registerBossDrops() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (!source.isBuiltin()) return;
            if (key.equals(entityLoot("ender_dragon"))) addDrop(table, STORM_CORE, 1.0F);
            if (key.equals(entityLoot("wither"))) addDrop(table, FROST_CORE, 1.0F);
            if (key.equals(entityLoot("elder_guardian"))) addDrop(table, TIDE_CORE, 1.0F);
            if (key.equals(entityLoot("warden"))) addDrop(table, EARTH_CORE, 1.0F);
            if (key.equals(entityLoot("blaze"))) addDrop(table, EMBER_CORE, .025F);
            if (key.equals(entityLoot("enderman"))) addDrop(table, VOID_CORE, .015F);
        });
    }

    private static ResourceKey<LootTable> entityLoot(String entity) {
        return ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath("minecraft", "entities/" + entity));
    }

    private static void addDrop(LootTable.Builder table, Item item, float chance) {
        LootPool.Builder pool = LootPool.lootPool()
            .add(LootItem.lootTableItem(item));
        if (chance < 1.0F) pool.when(LootItemRandomChanceCondition.randomChance(chance));
        table.withPool(pool);
    }

    static void cast(Player player, ServerLevel level, RelicAbility ability, float damage) {
        switch (ability) {
            case STORM -> {
                LivingEntity target = aimedTarget(player, level, 18, .72);
                Vec3 start = player.position().add(0, 1, 0);
                burst(level, start, ParticleTypes.ELECTRIC_SPARK, 72, .8);
                if (target != null) {
                    hurt(target, player, level, damage);
                    Vec3 strike = target.position().add(0, .8, 0);
                    particleLine(level, start, strike, ParticleTypes.ELECTRIC_SPARK, 18);
                    burst(level, strike, ParticleTypes.END_ROD, 32, .55);
                    int arcs = 0;
                    for (LivingEntity chained : nearby(target, level, 5)) {
                        if (chained == target || chained == player || arcs >= 2) continue;
                        hurt(chained, player, level, damage * .55F);
                        particleLine(level, strike, chained.position().add(0, .8, 0),
                            ParticleTypes.ELECTRIC_SPARK, 10);
                        arcs++;
                    }
                }
                play(level, player, sound("item.trident.thunder"), 1.25F, .65F);
            }
            case FROST -> {
                for (LivingEntity target : nearby(player, level, 7)) {
                    hurt(target, player, level, damage);
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 4));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                    target.setTicksFrozen(Math.max(target.getTicksFrozen(), 100));
                    burst(level, target.position(), ParticleTypes.SNOWFLAKE, 52, .65);
                    burst(level, target.position(), ParticleTypes.END_ROD, 18, .4);
                }
                for (int ring = 0; ring < 2; ring++) {
                    int points = 20 + ring * 8;
                    double radius = 2.5 + ring * 1.7;
                    for (int i = 0; i < points; i++) {
                        double angle = Math.PI * 2 * i / points;
                        Vec3 ice = player.position().add(Math.cos(angle) * radius, .2 + ring * .7,
                            Math.sin(angle) * radius);
                        burst(level, ice, ParticleTypes.SNOWFLAKE, 4, .08);
                    }
                }
                play(level, player, sound("block.glass.break"), 1.35F, .55F);
            }
            case EMBER -> {
                LivingEntity target = aimedTarget(player, level, 30, .58);
                Vec3 impact = target == null
                    ? player.position().add(player.getLookAngle().scale(10))
                    : target.position();
                for (int meteor = 0; meteor < 5; meteor++) {
                    double angle = Math.PI * 2 * meteor / 5.0;
                    Vec3 crash = impact.add(Math.cos(angle) * (meteor == 0 ? 0 : 1.8), 0,
                        Math.sin(angle) * (meteor == 0 ? 0 : 1.8));
                    burst(level, crash.add(0, 1.2, 0), ParticleTypes.FLAME, 34, .35);
                    burst(level, crash, ParticleTypes.LAVA, 5, .18);
                    burst(level, crash, ParticleTypes.LARGE_SMOKE, 14, .32);
                }
                if (target != null) {
                    hurt(target, player, level, damage);
                    target.igniteForSeconds(6);
                    for (LivingEntity splash : nearby(target, level, 3.5)) {
                        if (splash == player) continue;
                        hurt(splash, player, level, damage * .45F);
                        splash.igniteForSeconds(3);
                    }
                }
                play(level, player, sound("item.firecharge.use"), 1.1F, .8F);
            }
            case TIDE -> {
                Vec3 look = player.getLookAngle().normalize();
                for (LivingEntity target : nearby(player, level, 11)) {
                    Vec3 toTarget = target.position().subtract(player.position()).normalize();
                    if (look.dot(toTarget) > .35 && target != player) {
                        hurt(target, player, level, damage);
                        target.push(look.x * 1.7, .62, look.z * 1.7);
                        burst(level, target.position(), ParticleTypes.SPLASH, 38, .65);
                        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 45, 1));
                    }
                }
                for (int step = 1; step <= 8; step++) {
                    Vec3 wave = player.position().add(look.scale(step * 1.1));
                    double width = .65 + step * .2;
                    burst(level, wave, ParticleTypes.SPLASH, 18, width);
                    burst(level, wave.add(0, .55, 0), ParticleTypes.BUBBLE, 14, width * .75);
                    burst(level, wave, ParticleTypes.DRIPPING_WATER, 8, width * .5);
                }
                play(level, player, sound("item.trident.riptide_3"), 1.2F, .65F);
            }
            case EARTH -> {
                for (LivingEntity target : nearby(player, level, 6.5)) {
                    hurt(target, player, level, damage);
                    Vec3 away = target.position().subtract(player.position()).normalize();
                    target.push(away.x * 1.35, 1.0, away.z * 1.35);
                }
                for (int i = 0; i < 16; i++) {
                    double angle = Math.PI * 2 * i / 16.0;
                    double x = player.getX() + Math.cos(angle) * 3.2;
                    double z = player.getZ() + Math.sin(angle) * 3.2;
                    burst(level, new Vec3(x, player.getY(), z), ParticleTypes.SOUL, 14, .28);
                    burst(level, new Vec3(x, player.getY(), z), ParticleTypes.CLOUD, 8, .18);
                }
                summonGraveborn(player, level, 3);
                play(level, player, sound("entity.generic.explode"), 1.2F, .55F);
            }
            case VOID -> {
                Vec3 origin = player.position();
                Vec3 look = player.getLookAngle().normalize();
                double dx = look.x * 9;
                double dy = Math.max(-1.5, Math.min(1.5, look.y * 5));
                double dz = look.z * 9;
                boolean moved = level.noCollision(player, player.getBoundingBox().move(dx, dy, dz));
                if (moved) {
                    burst(level, origin, ParticleTypes.PORTAL, 100, .8);
                    burst(level, origin, ParticleTypes.REVERSE_PORTAL, 46, .45);
                    player.teleportTo(player.getX() + dx, player.getY() + dy, player.getZ() + dz);
                    burst(level, player.position(), ParticleTypes.PORTAL, 110, .9);
                    burst(level, player.position(), ParticleTypes.REVERSE_PORTAL, 58, .5);
                    burst(level, player.position(), ParticleTypes.END_ROD, 24, .45);
                    play(level, player, sound("entity.enderman.teleport"), 1.15F, .55F);
                }
            }
            case ARCHON -> {
                for (LivingEntity target : nearby(player, level, 12)) {
                    hurt(target, player, level, damage);
                    target.igniteForSeconds(5);
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    Vec3 away = target.position().subtract(player.position()).normalize();
                    target.push(away.x * 1.7, .9, away.z * 1.7);
                }
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 1));
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 1));
                player.heal(8.0F);
                burst(level, player.position(), ParticleTypes.PORTAL, 220, 1.5);
                burst(level, player.position(), ParticleTypes.END_ROD, 100, 1.0);
                burst(level, player.position(), ParticleTypes.SOUL_FIRE_FLAME, 90, 1.2);
                for (int i = 0; i < 24; i++) {
                    double angle = Math.PI * 2 * i / 24.0;
                    Vec3 ring = player.position().add(Math.cos(angle) * 5.5, .15, Math.sin(angle) * 5.5);
                    burst(level, ring, ParticleTypes.PORTAL, 8, .12);
                }
                summonGraveborn(player, level, 6);
                play(level, player, sound("item.totem.use"), 1.8F, .55F);
            }
        }
    }

    private static void summonGraveborn(Player player, ServerLevel level, int count) {
        var scoreboard = level.getScoreboard();
        var team = scoreboard.getPlayersTeam(player.getScoreboardName());
        if (team == null) {
            team = scoreboard.getPlayerTeam("abyssal_relics_graveborn");
            if (team == null) team = scoreboard.addPlayerTeam("abyssal_relics_graveborn");
            scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
        }
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count + .4;
            double x = player.getX() + Math.cos(angle) * (2.6 + (i % 2) * .45);
            double z = player.getZ() + Math.sin(angle) * (2.6 + (i % 2) * .45);
            BlockPos around = BlockPos.containing(x, player.getY(), z);
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, around);
            if (Math.abs(surface.getY() - player.blockPosition().getY()) > 4) {
                surface = player.blockPosition();
            }
            Entity created = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("zombie"))
                .create(level, EntitySpawnReason.TRIGGERED);
            if (!(created instanceof Zombie graveborn)) continue;
            graveborn.setPos(x, surface.getY() - .8, z);
            graveborn.setCustomName(Component.literal("Graveborn"));
            graveborn.setCustomNameVisible(true);
            graveborn.setPersistenceRequired();
            graveborn.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
            graveborn.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
            graveborn.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            graveborn.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 32, 0));
            graveborn.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 18, 1));
            graveborn.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 18, 0));
            scoreboard.addPlayerToTeam(graveborn.getScoreboardName(), team);
            level.addFreshEntity(graveborn);
            SUMMONED_GRAVEBORN.put(graveborn.getUUID(), 20 * 18);
            for (int p = 0; p < 5; p++) {
                level.sendParticles(ParticleTypes.SOUL, x, surface.getY() - .2, z, 8, .25, .1, .25, .02);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, surface.getY() - .2, z, 6, .2, .1, .2, .01);
            }
            Mob target = level.getEntitiesOfClass(Monster.class,
                graveborn.getBoundingBox().inflate(12), candidate -> candidate != graveborn
                    && !candidate.isAlliedTo(graveborn))
                .stream().min((left, right) -> Double.compare(left.distanceToSqr(graveborn), right.distanceToSqr(graveborn)))
                .orElse(null);
            if (target != null) graveborn.setTarget(target);
            else graveborn.getNavigation().moveTo(player, .9);
        }
    }

    private static void registerSummonCleanup() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<Map.Entry<UUID, Integer>> iterator = SUMMONED_GRAVEBORN.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Integer> entry = iterator.next();
                int remaining = entry.getValue() - 1;
                if (remaining > 0) {
                    entry.setValue(remaining);
                    continue;
                }
                for (ServerLevel level : server.getAllLevels()) {
                    Entity entity = level.getEntity(entry.getKey());
                    if (entity != null) {
                        level.sendParticles(ParticleTypes.SOUL, entity.getX(), entity.getY() + .5, entity.getZ(),
                            24, .4, .6, .4, .02);
                        entity.discard();
                    }
                }
                iterator.remove();
            }
        });
    }

    private static List<LivingEntity> nearby(LivingEntity center, ServerLevel level, double range) {
        return level.getEntitiesOfClass(LivingEntity.class,
            center.getBoundingBox().inflate(range), target -> target != center && target.isAlive()
                && !target.isAlliedTo(center));
    }

    private static void particleLine(ServerLevel level, Vec3 from, Vec3 to,
                                     net.minecraft.core.particles.ParticleOptions particle, int steps) {
        Vec3 delta = to.subtract(from);
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.add(delta.scale((double) i / steps));
            level.sendParticles(particle, point.x, point.y, point.z, 3, .08, .08, .08, .015);
        }
    }

    private static LivingEntity aimedTarget(Player player, ServerLevel level, double range, double minDot) {
        Vec3 direction = player.getLookAngle().normalize();
        return nearby(player, level, range).stream()
            .filter(target -> direction.dot(target.getEyePosition().subtract(player.getEyePosition()).normalize()) >= minDot)
            .min((left, right) -> Double.compare(left.distanceToSqr(player), right.distanceToSqr(player)))
            .orElse(null);
    }

    private static void hurt(LivingEntity target, Player player, ServerLevel level, float amount) {
        target.hurtServer(level, level.damageSources().playerAttack(player), amount);
    }

    private static void burst(ServerLevel level, Vec3 pos, net.minecraft.core.particles.ParticleOptions particle,
                              int count, double spread) {
        level.sendParticles(particle, pos.x, pos.y + 1, pos.z, count,
            spread, spread, spread, particle == ParticleTypes.FLAME ? .06 : .12);
    }

    private static SoundEvent sound(String path) {
        return BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(path));
    }

    private static void play(ServerLevel level, Player player,
                             net.minecraft.sounds.SoundEvent sound,
                             float volume, float pitch) {
        level.playSound(player, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}

enum RelicAbility {
    STORM, FROST, EMBER, TIDE, EARTH, VOID, ARCHON;

    static RelicAbility forId(String id) {
        return switch (id) {
            case "stormcaller" -> STORM;
            case "frostbite" -> FROST;
            case "emberfall" -> EMBER;
            case "tidebreaker" -> TIDE;
            case "earthshatter" -> EARTH;
            case "voidwalker" -> VOID;
            case "abyssal_archon" -> ARCHON;
            default -> throw new IllegalArgumentException("Unknown relic: " + id);
        };
    }
}

final class RelicWeaponItem extends Item {
    private final RelicAbility ability;
    private final float damage;
    private final int cooldownSeconds;

    RelicWeaponItem(Properties properties, RelicAbility ability, double damage, int cooldownSeconds) {
        super(properties);
        this.ability = ability;
        this.damage = (float) damage;
        this.cooldownSeconds = cooldownSeconds;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;
        if (ability == RelicAbility.ARCHON && !player.isShiftKeyDown()) return InteractionResult.SUCCESS;
        net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.CONSUME;
        player.getCooldowns().addCooldown(stack, cooldownSeconds * 20);
        AbyssalRelicsFabric.cast(player, serverLevel, ability, damage);
        return InteractionResult.SUCCESS;
    }

}
