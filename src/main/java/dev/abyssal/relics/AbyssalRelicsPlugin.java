package dev.abyssal.relics;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** Main plugin: item identity, survival drops, crafting, abilities, and progression. */
public final class AbyssalRelicsPlugin extends JavaPlugin implements Listener {
    private final Map<String, Weapon> weapons = new HashMap<>();
    private final Map<String, Long> cooldowns = new HashMap<>();
    private NamespacedKey itemKey;
    private NamespacedKey coreKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        itemKey = new NamespacedKey(this, "relic_weapon");
        coreKey = new NamespacedKey(this, "relic_core");
        defineWeapons();
        registerRecipes();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("Abyssal Relics is awake: six relics, seven abilities, one Archon.");
    }

    private void defineWeapons() {
        weapons.put("stormcaller", new Weapon("stormcaller", "Stormcaller", Material.DIAMOND_SWORD,
            "§b", "Tempest Break", "+4 melee damage · Right-click to blink-strike and call lightning.", 4));
        weapons.put("frostbite", new Weapon("frostbite", "Frostbite", Material.NETHERITE_AXE,
            "§3", "Glacial Prison", "+3 melee damage · Right-click to freeze nearby foes.", 3));
        weapons.put("emberfall", new Weapon("emberfall", "Emberfall", Material.BOW,
            "§6", "Solar Volley", "+2 melee damage · Right-click to loose a burning star-arrow.", 2));
        weapons.put("tidebreaker", new Weapon("tidebreaker", "Tidebreaker", Material.TRIDENT,
            "§9", "Riptide Rupture", "+4 melee damage · Right-click to unleash a tidal shockwave.", 4));
        weapons.put("earthshatter", new Weapon("earthshatter", "Earthshatter", Material.MACE,
            "§2", "Seismic Verdict", "+5 melee damage · Right-click to leap and crash down.", 5));
        weapons.put("voidwalker", new Weapon("voidwalker", "Voidwalker", Material.NETHERITE_SWORD,
            "§5", "Umbral Step", "+4 melee damage · Right-click to phase through space.", 4));
        weapons.put("abyssal_archon", new Weapon("abyssal_archon", "Abyssal Archon", Material.NETHERITE_SWORD,
            "§d§l", "Eclipse of Creation", "+14 melee damage · Shift + right-click to unleash the end.", 14));
    }

    private void registerRecipes() {
        addRelicRecipe("stormcaller", " A ", "SCS", " B ", Material.AMETHYST_SHARD, Material.DIAMOND_SWORD, Material.BLAZE_ROD);
        addRelicRecipe("frostbite", " P ", "ACA", " I ", Material.PACKED_ICE, Material.NETHERITE_AXE, Material.IRON_INGOT);
        addRelicRecipe("emberfall", "BMB", "ACA", " S ", Material.BLAZE_ROD, Material.BOW, Material.MAGMA_CREAM);
        addRelicRecipe("tidebreaker", "PPP", "TCT", " N ", Material.PRISMARINE_SHARD, Material.TRIDENT, Material.NAUTILUS_SHELL);
        addRelicRecipe("earthshatter", "EDE", "DCD", " M ", Material.ECHO_SHARD, Material.MACE, Material.DIAMOND);
        addRelicRecipe("voidwalker", "EEE", "NSN", " E ", Material.ENDER_EYE, Material.NETHERITE_SWORD, Material.ENDER_PEARL);

        ShapedRecipe ascension = new ShapedRecipe(key("forge_abyssal_archon"), weapon("abyssal_archon"));
        ascension.shape("ABC", "DEF", "GHI");
        String[] ids = {"stormcaller", "frostbite", "emberfall", "tidebreaker", "earthshatter", "voidwalker"};
        char[] slots = {'A', 'B', 'C', 'D', 'E', 'F'};
        for (int i = 0; i < ids.length; i++) ascension.setIngredient(slots[i], new RecipeChoice.ExactChoice(weapon(ids[i])));
        ascension.setIngredient('G', Material.NETHER_STAR);
        ascension.setIngredient('H', Material.BEACON);
        ascension.setIngredient('I', Material.DRAGON_EGG);
        Bukkit.addRecipe(ascension);
    }

    private void addRelicRecipe(String id, String row1, String row2, String row3,
                                Material outer, Material base, Material accent) {
        ShapedRecipe recipe = new ShapedRecipe(key("forge_" + id), weapon(id));
        recipe.shape(row1, row2, row3);
        recipe.setIngredient('C', new RecipeChoice.ExactChoice(core(id)));
        // The remaining symbols are chosen per recipe below, keeping every layout legible.
        switch (id) {
            case "stormcaller" -> { recipe.setIngredient('A', outer); recipe.setIngredient('S', base); recipe.setIngredient('B', accent); }
            case "frostbite" -> { recipe.setIngredient('P', outer); recipe.setIngredient('A', base); recipe.setIngredient('I', accent); }
            case "emberfall" -> { recipe.setIngredient('B', outer); recipe.setIngredient('M', accent); recipe.setIngredient('A', base); recipe.setIngredient('S', Material.STICK); }
            case "tidebreaker" -> { recipe.setIngredient('P', outer); recipe.setIngredient('T', base); recipe.setIngredient('N', accent); }
            case "earthshatter" -> { recipe.setIngredient('E', outer); recipe.setIngredient('D', accent); recipe.setIngredient('M', base); }
            case "voidwalker" -> { recipe.setIngredient('E', outer); recipe.setIngredient('N', base); recipe.setIngredient('S', accent); }
            default -> throw new IllegalArgumentException("Unknown relic " + id);
        }
        Bukkit.addRecipe(recipe);
    }

    private NamespacedKey key(String value) {
        return new NamespacedKey(this, value);
    }

    private ItemStack core(String id) {
        Material material = switch (id) {
            case "stormcaller" -> Material.HEART_OF_THE_SEA;
            case "frostbite" -> Material.WITHER_SKELETON_SKULL;
            case "emberfall" -> Material.FIRE_CHARGE;
            case "tidebreaker" -> Material.NAUTILUS_SHELL;
            case "earthshatter" -> Material.ECHO_SHARD;
            case "voidwalker" -> Material.ENDER_EYE;
            default -> Material.NETHER_STAR;
        };
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String title = switch (id) {
            case "stormcaller" -> "§bHeart of the Tempest";
            case "frostbite" -> "§3Glacier's Soul";
            case "emberfall" -> "§6Sunforged Ember";
            case "tidebreaker" -> "§9Abyssal Pearl";
            case "earthshatter" -> "§2Warden's Echo";
            case "voidwalker" -> "§5Riftbound Eye";
            default -> "§dAncient Core";
        };
        meta.displayName(LegacyComponentSerializer.legacySection().deserialize(title));
        meta.lore(List.of(Component.text("A primordial core. Forge it with its matching weapon base.")));
        meta.getPersistentDataContainer().set(coreKey, PersistentDataType.STRING, id);
        meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack weapon(String id) {
        Weapon info = weapons.get(id);
        if (info == null) return null;
        ItemStack item = new ItemStack(info.material());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(LegacyComponentSerializer.legacySection().deserialize(info.color() + "§l" + info.name()));
        meta.lore(List.of(
            LegacyComponentSerializer.legacySection().deserialize("§8✦ ABYSSAL RELIC"),
            LegacyComponentSerializer.legacySection().deserialize(info.color() + info.ability() + "§7"),
            LegacyComponentSerializer.legacySection().deserialize("§7" + info.description()),
            LegacyComponentSerializer.legacySection().deserialize(info.id().equals("abyssal_archon")
                ? "§8Shift + right-click to unleash its power" : "§8Right-click to unleash its power"),
            LegacyComponentSerializer.legacySection().deserialize("§8Forged in the ancient world")
        ));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.SHARPNESS, id.equals("abyssal_archon") ? 7 : 3, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);
        meta.setUnbreakable(true);
        item.setItemMeta(meta);
        return item;
    }

    private String weaponId(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        return stack.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        for (String id : weapons.keySet()) event.getPlayer().discoverRecipe(key("forge_" + id));
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        String id = weaponId(event.getItem());
        if (id == null || !weapons.containsKey(id)) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (id.equals("abyssal_archon") && !player.isSneaking()) {
            player.sendActionBar(net.kyori.adventure.text.Component.text("§dShift + right-click to unleash Eclipse of Creation"));
            return;
        }
        String cooldownKey = player.getUniqueId() + ":" + id;
        long now = System.currentTimeMillis();
        Long ready = cooldowns.get(cooldownKey);
        if (ready != null && ready > now) {
            long seconds = Math.max(1, (ready - now + 999) / 1000);
            if (getConfig().getBoolean("messages.ability_ready", true)) {
                player.sendActionBar(net.kyori.adventure.text.Component.text("§c" + seconds + "s until " + weapons.get(id).ability()));
            }
            return;
        }
        cooldowns.put(cooldownKey, now + getConfig().getLong("cooldowns." + id, 8) * 1000L);
        castAbility(player, id);
        if (getConfig().getBoolean("messages.ability_ready", true)) {
            player.sendActionBar(net.kyori.adventure.text.Component.text(weapons.get(id).color() + "✦ " + weapons.get(id).ability() + " unleashed"));
        }
    }

    private void castAbility(Player player, String id) {
        switch (id) {
            case "stormcaller" -> stormStrike(player);
            case "frostbite" -> frostNova(player);
            case "emberfall" -> solarArrow(player);
            case "tidebreaker" -> tidalRupture(player);
            case "earthshatter" -> earthSlam(player);
            case "voidwalker" -> voidStep(player);
            case "abyssal_archon" -> eclipse(player);
            default -> { }
        }
    }

    private void stormStrike(Player player) {
        Vector direction = player.getLocation().getDirection().normalize();
        player.setVelocity(direction.multiply(1.65).setY(Math.max(0.22, direction.getY() * 0.6)));
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_THUNDER, 1.2f, 0.8f);
        player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, player.getLocation().add(0, 1, 0), 50, .8, .8, .8, .2);
        LivingEntity target = lookTarget(player, 12, 2.2);
        if (target != null) {
            target.damage(8, player);
            target.getWorld().strikeLightningEffect(target.getLocation());
        }
    }

    private void frostNova(Player player) {
        Location center = player.getLocation();
        player.getWorld().playSound(center, Sound.BLOCK_GLASS_BREAK, 1.4f, .55f);
        player.getWorld().spawnParticle(Particle.SNOWFLAKE, center, 110, 5, 2, 5, .04);
        for (Entity entity : player.getNearbyEntities(6, 4, 6)) {
            if (entity instanceof LivingEntity target && !entity.equals(player)) {
                target.damage(6, player);
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 3));
                target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 80, 1));
            }
        }
    }

    private void solarArrow(Player player) {
        Arrow arrow = player.launchProjectile(Arrow.class);
        arrow.setVelocity(player.getLocation().getDirection().multiply(2.6));
        arrow.setFireTicks(120);
        arrow.setCritical(true);
        arrow.setDamage(10);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1, 1.3f);
        player.getWorld().spawnParticle(Particle.FLAME, player.getEyeLocation(), 24, .2, .2, .2, .06);
    }

    private void tidalRupture(Player player) {
        Location origin = player.getLocation();
        Vector forward = origin.getDirection().setY(0).normalize();
        player.getWorld().playSound(origin, Sound.ITEM_TRIDENT_RIPTIDE_3, 1.4f, .75f);
        for (int step = 1; step <= 7; step++) {
            Location pulse = origin.clone().add(forward.clone().multiply(step)).add(0, .6, 0);
            player.getWorld().spawnParticle(Particle.SPLASH, pulse, 28, 1.5, .8, 1.5, .15);
            for (Entity entity : player.getWorld().getNearbyEntities(pulse, 1.8, 1.5, 1.8)) {
                if (entity instanceof LivingEntity target && !entity.equals(player)) {
                    target.damage(7, player);
                    Vector push = forward.clone().multiply(1.25).setY(.45);
                    target.setVelocity(push);
                }
            }
        }
    }

    private void earthSlam(Player player) {
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, .8f, .65f);
        player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 25, .5, .2, .5, .05);
        player.setVelocity(player.getLocation().getDirection().setY(0).multiply(.7).setY(1.15));
        UUID uuid = player.getUniqueId();
        Bukkit.getScheduler().runTaskLater(this, () -> {
            Player user = Bukkit.getPlayer(uuid);
            if (user == null || !user.isOnline()) return;
            Location impact = user.getLocation();
            user.getWorld().playSound(impact, Sound.ENTITY_GENERIC_EXPLODE, 1.4f, .65f);
            user.getWorld().spawnParticle(Particle.BLOCK, impact, 100, 3, .4, 3, 1,
                impact.getBlock().getType().isSolid() ? impact.getBlock().getBlockData() : Material.STONE.createBlockData());
            user.getWorld().spawnParticle(Particle.CRIT, impact, 55, 3, 1, 3, .4);
            for (Entity entity : user.getNearbyEntities(5.5, 3.5, 5.5)) {
                if (entity instanceof LivingEntity target && !entity.equals(user)) {
                    target.damage(10, user);
                    Vector knockback = target.getLocation().toVector().subtract(impact.toVector()).normalize().multiply(1.35).setY(.75);
                    target.setVelocity(knockback);
                }
            }
        }, 12L);
    }

    private void voidStep(Player player) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();
        RayTraceResult hit = player.getWorld().rayTraceBlocks(eye, direction, 14, FluidCollisionMode.NEVER, true);
        Location anchor = hit == null ? player.getLocation().add(direction.clone().multiply(9))
            : hit.getHitPosition().toLocation(player.getWorld()).subtract(direction.clone().multiply(1.2));
        Location destination = safeLanding(anchor, player);
        if (destination == null) {
            player.sendActionBar(net.kyori.adventure.text.Component.text("§5The void has no safe foothold."));
            return;
        }
        Location old = player.getLocation();
        player.getWorld().spawnParticle(Particle.PORTAL, old.add(0, 1, 0), 45, .4, .7, .4, .6);
        player.getWorld().playSound(old, Sound.ENTITY_ENDERMAN_TELEPORT, 1, .8f);
        player.teleport(destination.setDirection(player.getLocation().getDirection()));
        player.getWorld().spawnParticle(Particle.REVERSE_PORTAL, player.getLocation().add(0, 1, 0), 45, .4, .7, .4, .6);
    }

    private Location safeLanding(Location anchor, Player player) {
        int x = anchor.getBlockX();
        int z = anchor.getBlockZ();
        int y = anchor.getBlockY();
        int[][] offsets = {{0,0},{1,0},{-1,0},{0,1},{0,-1},{1,1},{-1,1},{1,-1},{-1,-1}};
        for (int[] offset : offsets) {
            for (int dy = 1; dy >= -2; dy--) {
                int bx = x + offset[0], by = y + dy, bz = z + offset[1];
                if (by <= player.getWorld().getMinHeight() || by + 1 >= player.getWorld().getMaxHeight()) continue;
                if (!player.getWorld().getWorldBorder().isInside(new Location(player.getWorld(), bx + .5, by + 1, bz + .5))) continue;
                if (player.getWorld().getBlockAt(bx, by, bz).getType().isSolid()
                    && player.getWorld().getBlockAt(bx, by + 1, bz).isPassable()
                    && player.getWorld().getBlockAt(bx, by + 2, bz).isPassable()) {
                    return new Location(player.getWorld(), bx + .5, by + 1, bz + .5);
                }
            }
        }
        return null;
    }

    private void eclipse(Player player) {
        Location center = player.getLocation();
        player.getWorld().playSound(center, Sound.ITEM_TOTEM_USE, 2, .55f);
        player.getWorld().playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.8f, .55f);
        player.getWorld().spawnParticle(Particle.SONIC_BOOM, center.clone().add(0, 1, 0), 3, 2, 1, 2, .15);
        player.getWorld().spawnParticle(Particle.PORTAL, center.clone().add(0, 1, 0), 240, 8, 3, 8, 1.2);
        player.getWorld().spawnParticle(Particle.FLASH, center.clone().add(0, 1, 0), 2, 1, 1, 1, 0);
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 1));
        for (Entity entity : player.getNearbyEntities(12, 7, 12)) {
            if (entity instanceof LivingEntity target && !entity.equals(player)) {
                target.damage(24, player);
                target.setFireTicks(100);
                target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 100, 1));
                Vector launch = target.getLocation().toVector().subtract(center.toVector()).normalize().multiply(1.7).setY(.9);
                target.setVelocity(launch);
            }
        }
        player.setHealth(Math.min(maxHealth(player), player.getHealth() + 8));
    }

    private double maxHealth(Player player) {
        var attribute = player.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20 : attribute.getValue();
    }

    private LivingEntity lookTarget(Player player, double range, double radius) {
        RayTraceResult result = player.getWorld().rayTraceEntities(player.getEyeLocation(), player.getEyeLocation().getDirection(), range,
            radius, entity -> entity instanceof LivingEntity && !entity.equals(player));
        return result != null && result.getHitEntity() instanceof LivingEntity target ? target : null;
    }

    @EventHandler
    public void onWeaponDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player) || !(event.getEntity() instanceof LivingEntity target)) return;
        String id = weaponId(player.getInventory().getItemInMainHand());
        Weapon info = id == null ? null : weapons.get(id);
        if (info == null) return;
        event.setDamage(event.getDamage() + info.bonusDamage());
        switch (id) {
            case "stormcaller" -> target.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, target.getLocation().add(0, .8, 0), 12, .3, .4, .3, .15);
            case "frostbite" -> target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1));
            case "emberfall" -> target.setFireTicks(Math.max(target.getFireTicks(), 60));
            case "tidebreaker" -> target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 40, 0));
            case "earthshatter" -> target.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 50, 0));
            case "voidwalker" -> target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 40, 0));
            case "abyssal_archon" -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 100, 1));
                player.setHealth(Math.min(maxHealth(player), player.getHealth() + 2));
                player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1));
            }
            default -> { }
        }
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {
        EntityType type = event.getEntity().getType();
        if (type == EntityType.ENDER_DRAGON) {
            event.getDrops().add(core("stormcaller"));
        } else if (type == EntityType.WITHER) {
            event.getDrops().add(core("frostbite"));
        } else if (type == EntityType.ELDER_GUARDIAN) {
            event.getDrops().add(core("tidebreaker"));
        } else if (type == EntityType.WARDEN) {
            event.getDrops().add(core("earthshatter"));
        } else if (type == EntityType.BLAZE && chance(getConfig().getDouble("drops.blaze_core_chance", .025))) {
            event.getDrops().add(core("emberfall"));
        } else if (type == EntityType.ENDERMAN && chance(getConfig().getDouble("drops.enderman_core_chance", .015))) {
            event.getDrops().add(core("voidwalker"));
        }
    }

    private boolean chance(double probability) {
        return ThreadLocalRandom.current().nextDouble() < Math.max(0, Math.min(1, probability));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage("§8§m----------§r §5§lABYSSAL RELICS §8§m----------");
            sender.sendMessage("§7Hunt the Dragon, Wither, Elder Guardian and Warden for four ancient cores.");
            sender.sendMessage("§7Blazes and Endermen may drop the last two. Forge each core with its weapon base.");
            sender.sendMessage("§dCollect all six relics + a Nether Star + Beacon + Dragon Egg to forge the Archon.");
            sender.sendMessage("§8Use each relic's right-click ability. The Archon requires shift + right-click.");
            if (sender.hasPermission("abyssalrelics.admin")) sender.sendMessage("§7Admin: §f/relics give <player> <weapon|all>");
            return true;
        }
        if (!args[0].equalsIgnoreCase("give") || !sender.hasPermission("abyssalrelics.admin")) {
            sender.sendMessage("§cUsage: /relics give <player> <weapon|all> (admin only)");
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /relics give <player> <" + String.join("|", weapons.keySet()) + "|all>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cThat player must be online.");
            return true;
        }
        String requested = args[2].toLowerCase(Locale.ROOT);
        if (requested.equals("all")) {
            weapons.keySet().forEach(id -> target.getInventory().addItem(weapon(id)));
            sender.sendMessage("§aGave every relic and the Archon to " + target.getName() + ".");
            return true;
        }
        if (!weapons.containsKey(requested)) {
            sender.sendMessage("§cUnknown weapon. Try: " + String.join(", ", weapons.keySet()));
            return true;
        }
        target.getInventory().addItem(weapon(requested));
        sender.sendMessage("§aGave " + weapons.get(requested).name() + " to " + target.getName() + ".");
        return true;
    }

    private record Weapon(String id, String name, Material material, String color,
                          String ability, String description, double bonusDamage) { }
}
