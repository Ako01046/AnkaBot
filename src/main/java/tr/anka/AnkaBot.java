package tr.anka;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import java.util.*;

public class AnkaBot extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private final Map<UUID, BotVeri> botlar = new HashMap<>();
    private final Map<String, Material> takimYunleri = Map.of(
        "kirmizi", Material.RED_WOOL, "mavi", Material.BLUE_WOOL, "yesil", Material.GREEN_WOOL, "sari", Material.YELLOW_WOOL
    );
    private final Map<String, Color> deriRenkleri = Map.of(
        "kirmizi", Color.RED, "mavi", Color.BLUE, "yesil", Color.GREEN, "sari", Color.YELLOW
    );

    @Override
    public void onEnable() {
        PluginCommand cmd = getCommand("bot");
        if (cmd != null) { cmd.setExecutor(this); cmd.setTabCompleter(this); }
        Bukkit.getPluginManager().registerEvents(this, this);
        yapayZekaDongusu();
    }

    @Override
    public void onDisable() {
        for (UUID u : botlar.keySet()) {
            Entity e = Bukkit.getEntity(u);
            if (e != null) e.remove();
        }
        botlar.clear();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String... args) {
        List<String> a = Arrays.asList(args);
        List<String> liste = new ArrayList<>();
        if (!sender.isOp()) return liste;
        if (a.size() == 1) liste.addAll(List.of("ekle", "silhepsi", "liste"));
        else if (a.size() == 2 && a.get(0).equalsIgnoreCase("ekle")) liste.addAll(List.of("kirmizi", "mavi", "yesil", "sari"));
        else if (a.size() == 3 && a.get(0).equalsIgnoreCase("ekle")) liste.addAll(List.of("1", "2", "3", "4"));
        String son = a.get(a.size() - 1).toLowerCase();
        return liste.stream().filter(s -> s.startsWith(son)).toList();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String... args) {
        if (!(sender instanceof Player p)) return true;
        String prf = "§8[§eAnkaBot§8] ";
        if (!p.isOp()) { p.sendMessage(prf + "§cYetkin yok!"); return true; }

        List<String> a = Arrays.asList(args);
        if (a.isEmpty()) {
            p.sendMessage(prf + "§e/bot ekle <kirmizi|mavi|yesil|sari> [adet] §7- Savasan AnkaBot ekler");
            p.sendMessage(prf + "§e/bot liste | silhepsi");
            return true;
        }
        String alt = a.get(0).toLowerCase();
        if (alt.equals("ekle") && a.size() >= 2) {
            String takim = a.get(1).toLowerCase();
            if (!takimYunleri.containsKey(takim)) { p.sendMessage(prf + "§cTakimlar: kirmizi, mavi, yesil, sari"); return true; }
            int adet = a.size() >= 3 ? Math.min(8, Math.max(1, Integer.parseInt(a.get(2)))) : 1;
            for (int i = 0; i < adet; i++) botOlustur(p.getLocation(), takim);
            p.sendMessage(prf + "§a" + adet + " adet §eAnkaBot §a(" + takim.toUpperCase() + ") savasa katildi!");
        } else if (alt.equals("silhepsi")) {
            onDisable();
            p.sendMessage(prf + "§cTum AnkaBot karakterleri silindi!");
        } else if (alt.equals("liste")) {
            p.sendMessage(prf + "§eAktif AnkaBot Sayisi: §f" + botlar.size());
        }
        return true;
    }

    private void botOlustur(Location loc, String takim) {
        Husk bot = (Husk) loc.getWorld().spawnEntity(loc, EntityType.HUSK);
        bot.setCustomName("§eAnkaBot");
        bot.setCustomNameVisible(true);
        bot.setSilent(true);
        bot.setAdult();
        bot.setRemoveWhenFarAway(false);
        bot.setMaxHealth(20.0);
        bot.setHealth(20.0);

        ItemStack kafa = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta sm = (SkullMeta) kafa.getItemMeta();
        if (sm != null) { sm.setOwningPlayer(Bukkit.getOfflinePlayer("Steve")); kafa.setItemMeta(sm); }

        bot.getEquipment().setHelmet(kafa);
        bot.getEquipment().setChestplate(renkliZirh(Material.LEATHER_CHESTPLATE, deriRenkleri.get(takim)));
        bot.getEquipment().setLeggings(renkliZirh(Material.LEATHER_LEGGINGS, deriRenkleri.get(takim)));
        bot.getEquipment().setBoots(renkliZirh(Material.LEATHER_BOOTS, deriRenkleri.get(takim)));
        bot.getEquipment().setItemInMainHand(new ItemStack(Material.STONE_SWORD));
        bot.getEquipment().setItemInOffHand(new ItemStack(takimYunleri.get(takim), 64));

        botlar.put(bot.getUniqueId(), new BotVeri(takim, loc.clone()));
    }

    private ItemStack renkliZirh(Material m, Color c) {
        ItemStack i = new ItemStack(m);
        LeatherArmorMeta meta = (LeatherArmorMeta) i.getItemMeta();
        meta.setColor(c);
        i.setItemMeta(meta);
        return i;
    }

    private void yapayZekaDongusu() {
        new BukkitRunnable() {
            int tick = 0;
            @Override
            public void run() {
                tick++;
                for (UUID u : new ArrayList<>(botlar.keySet())) {
                    Entity en = Bukkit.getEntity(u);
                    if (!(en instanceof Husk bot) || bot.isDead()) { botlar.remove(u); continue; }
                    BotVeri veri = botlar.get(u);

                    LivingEntity hedef = null;
                    double enYakin = 35.0;

                    for (Entity e : bot.getNearbyEntities(35, 15, 35)) {
                        if (e instanceof Player p && p.getGameMode() == GameMode.SURVIVAL) {
                            double d = p.getLocation().distance(bot.getLocation());
                            if (d < enYakin) { enYakin = d; hedef = p; }
                        } else if (e instanceof Husk digerBot && botlar.containsKey(digerBot.getUniqueId())) {
                            BotVeri digerVeri = botlar.get(digerBot.getUniqueId());
                            if (!digerVeri.takim.equals(veri.takim)) {
                                double d = digerBot.getLocation().distance(bot.getLocation());
                                if (d < enYakin) { enYakin = d; hedef = digerBot; }
                            }
                        }
                    }

                    if (hedef != null) {
                        bot.setTarget(hedef);
                        Vector yon = hedef.getLocation().toVector().subtract(bot.getLocation().toVector()).normalize();
                        Location bakis = bot.getLocation().setDirection(yon);
                        bot.setRotation(bakis.getYaw(), bakis.getPitch());

                        Location onAlt = bot.getLocation().add(yon.getX() * 1.1, -1, yon.getZ() * 1.1);
                        Block b = onAlt.getBlock();
                        if (b.getType() == Material.AIR && bot.getLocation().getY() > 45) {
                            b.setType(takimYunleri.get(veri.takim));
                            bot.swingOffHand();
                        }

                        if (enYakin <= 3.2 && tick % 2 == 0) {
                            bot.swingMainHand();
                            hedef.damage(4.0, bot);
                            hedef.setVelocity(yon.multiply(0.45).setY(0.28));
                        }
                    }

                    if (tick % 4 == 0) {
                        String takimOnEk = veri.takim.equals("kirmizi") ? "RED_" :
                                           veri.takim.equals("mavi") ? "BLUE_" :
                                           veri.takim.equals("yesil") ? "GREEN_" : "YELLOW_";
                        for (int x = -3; x <= 3; x++) {
                            for (int y = -2; y <= 2; y++) {
                                for (int z = -3; z <= 3; z++) {
                                    Block blok = bot.getLocation().add(x, y, z).getBlock();
                                    if (blok.getBlockData() instanceof Bed) {
                                        if (!blok.getType().name().startsWith(takimOnEk)) {
                                            blok.setType(Material.AIR);
                                            bot.swingMainHand();
                                            Bukkit.broadcastMessage("§8[§eAnkaBot§8] §eAnkaBot §fbir yatak kirdi!");
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }.runTaskTimer(this, 10L, 5L);
    }

    @EventHandler
    public void onBotTarget(EntityTargetLivingEntityEvent e) {
        if (!botlar.containsKey(e.getEntity().getUniqueId())) return;
        BotVeri v1 = botlar.get(e.getEntity().getUniqueId());
        if (e.getTarget() != null && botlar.containsKey(e.getTarget().getUniqueId())) {
            BotVeri v2 = botlar.get(e.getTarget().getUniqueId());
            if (v1.takim.equals(v2.takim)) e.setCancelled(true);
        }
    }

    @EventHandler
    public void onBotDeath(EntityDeathEvent e) {
        if (botlar.containsKey(e.getEntity().getUniqueId())) {
            e.getDrops().clear();
            e.setDroppedExp(0);
            botlar.remove(e.getEntity().getUniqueId());
        }
    }

    static class BotVeri {
        String takim;
        Location dogus;
        BotVeri(String takim, Location dogus) { this.takim = takim; this.dogus = dogus; }
    }
}
