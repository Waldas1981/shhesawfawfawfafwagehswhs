package dev.abyssal.relics.fabric;

import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInLootTables;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.valueproviders.ConstantValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.chat.Component;

/** Fabric 26.3 implementation of the relics: no commands required. */
public final class AbyssalRelicsFabric implements ModInitializer {
    public static final String MOD_ID = "abyssal_relics";

    public static final Item STORM_CORE = core("storm_core", "heart_of_the_sea");
    public static final Item FROST_CORE = core("frost_core", "wither_skeleton_skull");
    public static final Item EMBER_CORE = core("ember_core", "fire_charge");
    public static final Item TIDE_CORE = core("tide_core", "nautilus_shell");
    public static final Item EARTH_CORE = core("earth_core", "echo_shard");
    public static final Item VOID_CORE = core("void_core", "ender_eye");

    public static final Item STORMCALLER = relic("stormcaller", "diamond_sword", 4, 8, 8);
    public static final Item FROSTBITE = relic("frostbite", "netherite_axe", 3, 6, 10);
    public static final Item EMBERFALL = relic("emberfall", "bow", 2, 9, 4);
    public static final Item TIDEBREAKER = relic("tidebreaker", "trident", 4, 7, 9);
    public static final Item EARTHSHATTER = relic("earthshatter", "mace", 5, 10, 12);
    public static final Item VOIDWALKER = relic("voidwalker", "netherite_sword", 4, 8, 8);
    public static final Item ABYSSAL_ARCHON = relic("abyssal_archon", "netherite_sword", 14, 24, 24);

    private static final List<Item> WEAPONS = List.of(STORMCALLER, FROSTBITE, EMBERFALL,
        TIDEBREAKER, EARTHSHATTER, VOIDWALKER, ABYSSAL_ARCHON);
    private static final List<Item> CORES = List.of(STORM_CORE, FROST_CORE, EMBER_CORE,
        TIDE_CORE, EARTH_CORE, VOID_CORE);

    @Override
    public void onInitialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
            .register(entries -> WEAPONS.forEach(entries::accept));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
            .register(entries -> CORES.forEach(entries::accept));
        registerBossDrops();
    }

    private static Item core(String path, String vanillaModel) {
        Identifier id = id(path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item.Properties properties = new Item.Properties().setId(key)
            .component(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace(vanillaModel));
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
            if (key.equals(BuiltInLootTables.ENDER_DRAGON)) addDrop(table, STORM_CORE, 1.0F);
            if (key.equals(BuiltInLootTables.WITHER)) addDrop(table, FROST_CORE, 1.0F);
            if (key.equals(BuiltInLootTables.ELDER_GUARDIAN)) addDrop(table, TIDE_CORE, 1.0F);
            if (key.equals(BuiltInLootTables.WARDEN)) addDrop(table, EARTH_CORE, 1.0F);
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
            .setRolls(ConstantValue.exactly(1))
            .add(LootItem.lootTableItem(item));
        if (chance < 1.0F) pool.when(LootItemRandomChanceCondition.randomChance(chance));
        table.withPool(pool);
    }

    static void cast(Player player, ServerLevel level, RelicAbility ability, float damage) {
        switch (ability) {
            case STORM -> {
                LivingEntity target = aimedTarget(player, level, 14, .78);
                burst(level, player.position(), ParticleTypes.ELECTRIC_SPARK, 42, 0.65);
                if (target != null) {
                    hurt(target, player, level, damage);
                    level.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1,
                        target.getZ(), 1, 0, 0, 0, 0);
                }
                play(level, player, SoundEvents.ITEM_TRIDENT_THUNDER, 1.1F, .75F);
            }
            case FROST -> {
                for (LivingEntity target : nearby(player, level, 6)) {
                    hurt(target, player, level, damage);
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 3));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                }
                burst(level, player.position(), ParticleTypes.SNOWFLAKE, 110, 1.1);
                play(level, player, SoundEvents.BLOCK_GLASS_BREAK, 1.25F, .65F);
            }
            case EMBER -> {
                LivingEntity target = aimedTarget(player, level, 28, .6);
                if (target != null) {
                    hurt(target, player, level, damage);
                    target.igniteForSeconds(5);
                    burst(level, target.position(), ParticleTypes.FLAME, 24, .35);
                } else {
                    Vec3 end = player.position().add(player.getLookAngle().scale(9));
                    burst(level, end, ParticleTypes.FLAME, 36, .5);
                }
                play(level, player, SoundEvents.ITEM_FIRECHARGE_USE, 1, 1.25F);
            }
            case TIDE -> {
                Vec3 look = player.getLookAngle().normalize();
                for (LivingEntity target : nearby(player, level, 9)) {
                    Vec3 toTarget = target.position().subtract(player.position()).normalize();
                    if (look.dot(toTarget) > .3) {
                        hurt(target, player, level, damage);
                        target.push(look.x * 1.35, .45, look.z * 1.35);
                        burst(level, target.position(), ParticleTypes.SPLASH, 22, .5);
                    }
                }
                play(level, player, SoundEvents.ITEM_TRIDENT_RIPTIDE_3, 1.1F, .8F);
            }
            case EARTH -> {
                for (LivingEntity target : nearby(player, level, 5.5)) {
                    hurt(target, player, level, damage);
                    Vec3 away = target.position().subtract(player.position()).normalize();
                    target.push(away.x * 1.2, .8, away.z * 1.2);
                }
                burst(level, player.position(), ParticleTypes.CLOUD, 80, 1.2);
                burst(level, player.position(), ParticleTypes.CRIT, 36, .7);
                play(level, player, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.1F, .7F);
            }
            case VOID -> {
                Vec3 look = player.getLookAngle().normalize();
                boolean moved = player.randomTeleport(player.getX() + look.x * 8,
                    player.getY() + Math.max(-1.5, Math.min(1.5, look.y * 5)),
                    player.getZ() + look.z * 8, true);
                if (moved) {
                    burst(level, player.position(), ParticleTypes.PORTAL, 80, .8);
                    play(level, player, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1, .8F);
                } else {
                    player.displayClientMessage(Component.literal("§5The void has no safe foothold."), true);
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
                burst(level, player.position(), ParticleTypes.PORTAL, 180, 1.3);
                burst(level, player.position(), ParticleTypes.FLASH, 2, .2);
                play(level, player, SoundEvents.ITEM_TOTEM_USE, 1.8F, .55F);
            }
        }
    }

    private static List<LivingEntity> nearby(Player player, ServerLevel level, double range) {
        return level.getEntitiesOfClass(LivingEntity.class,
            player.getBoundingBox().inflate(range), target -> target != player && target.isAlive());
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

    private static void play(ServerLevel level, Player player,
                             net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound,
                             float volume, float pitch) {
        level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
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
        if (ability == RelicAbility.ARCHON && !player.isShiftKeyDown()) {
            player.displayClientMessage(Component.literal("§dHold sneak and right-click to use Eclipse of Creation."), true);
            return InteractionResult.SUCCESS;
        }
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResult.CONSUME;
        player.getCooldowns().addCooldown(this, cooldownSeconds * 20);
        AbyssalRelicsFabric.cast(player, serverLevel, ability, damage);
        player.displayClientMessage(Component.literal("§d✦ " + abilityName(ability) + " unleashed"), true);
        return InteractionResult.SUCCESS;
    }

}
