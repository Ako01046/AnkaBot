package tr.anka;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.command.*;
import org.bukkit.configuration.file.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import java.io.*;
import java.util.*;

public class AnkaBot extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private final Map<UUID, BotVeri> botlar = new HashMap<>();
    private final Set<String> aktifDunyalar = new HashSet<>();
    private final Set<String> bekleyenDunyalar = new HashSet<>();
    private File botFile;
    private FileConfiguration botCfg;

    private final List<String> tumRenkler = List.of(
        "kirmizi", "mavi", "yesil", "sari", "beyaz", "gri", "pembe", "turkuaz", "turuncu", "mor", "siyah", "acikmavi"
    );

    @Override
    public void onEnable() {
        dosyaYukle();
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

    private void dosyaYukle() {
        botFile = new File(getDataFolder(), "botlar.yml");
        if (!botFile.exists()) {
            getDataFolder().mkdirs();
            botCfg = new YamlConfiguration();
            try { botCfg.save(botFile); } catch (IOException ignored) {}
        }
        botCfg = YamlConfiguration.loadConfiguration(botFile);
    }

    private void dosyaKaydet() {
        try { botCfg.save(botFile); } catch (IOException ignored) {}
    }

    private Material yunBul(String r) {
        return switch (r) {
            case "kirmizi" -> Material.RED_WOOL;
            case "mavi" -> Material.BLUE_WOOL;
            case "yesil" -> Material.GREEN_WOOL;
            case "sari" -> Material.YELLOW_WOOL;
            case "beyaz" -> Material.WHITE_WOOL;
            case "gri" -> Material.GRAY_WOOL;
            case "pembe" -> Material.PINK_WOOL;
            case "turkuaz" -> Material.CYAN_WOOL;
            case "turuncu" -> Material.ORANGE_WOOL;
            case "mor" -> Material.PURPLE_WOOL;
            case "siyah" -> Material.BLACK_WOOL;
            default -> Material.LIGHT_BLUE_WOOL;
        };
    }

    private Color deriRenkBul(String r) {
        return switch (r) {
            case "kirmizi" -> Color.RED;
            case "mavi" -> Color.BLUE;
            case "yesil" -> Color.GREEN;
            case "sari" -> Color.YELLOW;
            case "beyaz" -> Color.WHITE;
            case "gri" -> Color.GRAY;
            case "pembe" -> Color.FUCHSIA;
            case "turkuaz" -> Color.AQUA;
            case "turuncu" -> Color.ORANGE;
            case "mor" -> Color.PURPLE;
            case "siyah" -> Color.BLACK;
            default -> Color.TEAL;
        };
    }

    private String yatakOnEkBul(String r) {
        return switch (r) {
            case "kirmizi" -> "RED_";
            case "mavi" -> "BLUE_";
            case "yesil" -> "GREEN_";
            case "sari" -> "YELLOW_";
            case "beyaz" -> "WHITE_";
            case "gri" -> "GRAY_";
            case "pembe" -> "PINK_";
            case "turkuaz" -> "CYAN_";
            case "turuncu" -> "ORANGE_";
            case "mor" -> "PURPLE_";
            case "siyah" -> "BLACK_";
            default -> "LIGHT_BLUE_";
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String... args) {
        List<String> a = Arrays.asList(args);
        List<String> liste = new ArrayList<>();
        if (!sender.isOp()) return liste;
        if (a.size() == 1) {
            liste.addAll(List.of("noktaekle", "baslat", "durdur", "ekle", "silhepsi", "liste"));
        } else if (a.size() == 2) {
            String alt = a.get(0).toLowerCase();
            if (alt.equals("ekle")) liste.addAll(tumRenkler);
            else if (List.of("noktaekle", "baslat", "durdur").contains(alt)) {
                for (World w : Bukkit.getWorlds()) liste.add(w.getName());
            }
        } else if (a.size() == 3) {
            String alt = a.get(0).toLowerCase();
            if (alt.equals("noktaekle")) liste.addAll(tumRenkler);
            else if (alt.equals("ekle")) liste.addAll(List.of("1", "2", "3", "4"));
        }
        String son = a.get(a.size() - 1).toLowerCase();
        return liste.stream().filter(s -> s.toLowerCase().startsWith(son)).toList();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String... args) {
        if (!(sender instanceof Player p)) return true;
        String prf = "§8[§eAnkaBot§8] ";
        if (!p.isOp()) { p.sendMessage(prf + "§cYetkin yok!"); return true; }

        List<String> a = Arrays.asList(args);
        if (a.isEmpty()) {
            p.sendMessage(prf + "§e/bot noktaekle <dunya> <takim> §7- Bot dogus noktasi ekler");
            p.sendMessage(prf + "§e/bot baslat <dunya> §7- Dunyadaki botlari manuel baslatir");
            p.sendMessage(prf + "§e/bot durdur <dunya> §7- Dunyadaki botlari durdurur");
            p.sendMessage(prf + "§e/bot ekle <takim> [adet] | liste | silhepsi");
            return true;
        }

        String alt = a.get(0).toLowerCase();
        if (alt.equals("noktaekle") && a.size() >= 3) {
            String dunya = a.get(1);
            String takim = a.get(2).toLowerCase();
            if (!tumRenkler.contains(takim)) { p.sendMessage(prf + "§cGecersiz renk! 12 renkten birini sec."); return true; }
            botCfg.set("dunyalar." + dunya + "." + takim, p.getLocation());
            dosyaKaydet();
            p.sendMessage(prf + "§a" + dunya + " §edunyasina §a" + takim.toUpperCase() + " §abot noktasi kaydedildi!");
        } else if (alt.equals("baslat") && a.size() >= 2) {
            String dunya = a.get(1);
            if (!botCfg.contains("dunyalar." + dunya)) { p.sendMessage(prf + "§cBu dunyada kayitli bot noktasi yok!"); return true; }
            dunyaBotlariniBaslat(dunya);
            p.sendMessage(prf + "§a" + dunya + " dunyasinda §eAnkaBot §akarakterleri baslatildi!");
        } else if (alt.equals("durdur") && a.size() >= 2) {
            dunyaBotlariniDurdur(a.get(1));
            p.sendMessage(prf + "§c" + a.get(1) + " dunyasindaki botlar durduruldu!");
        } else if (alt.equals("ekle") && a.size() >= 2) {
            String takim = a.get(1).toLowerCase();
            if (!tumRenkler.contains(takim)) { p.sendMessage(prf + "§cGecersiz renk!"); return true; }
            int adet = a.size() >= 3 ? Math.min(12, Math.max(1, Integer.parseInt(a.get(2)))) : 1;
            for (int i = 0; i < adet; i++) botOlustur(p.getLocation(), takim, p.getWorld().getName());
            p.sendMessage(prf + "§a" + adet + " adet §eAnkaBot §a(" + takim.toUpperCase() + ") savasa katildi!");
        } else if (alt.equals("silhepsi")) {
            aktifDunyalar.clear();
            onDisable();
            p.sendMessage(prf + "§cTum AnkaBot karakterleri silindi!");
        } else if (alt.equals("liste")) {
            p.sendMessage(prf + "§eAktif AnkaBot Sayisi: §f" + botlar.size());
        }
        return true;
    }
    private void dunyaBotlariniBaslat(String dunya) {
        if (!botCfg.contains("dunyalar." + dunya)) return;
        dunyaBotlariniDurdur(dunya);
        aktifDunyalar.add(dunya);
        for (String takim : botCfg.getConfigurationSection("dunyalar." + dunya).getKeys(false)) {
            Location loc = botCfg.getLocation("dunyalar." + dunya + "." + takim);
            if (loc != null) botOlustur(loc, takim, dunya);
        }
    }

    private void dunyaBotlariniDurdur(String dunya) {
        aktifDunyalar.remove(dunya);
        for (UUID u : new ArrayList<>(botlar.keySet())) {
            if (botlar.get(u).dunya.equalsIgnoreCase(dunya)) {
                Entity e = Bukkit.getEntity(u);
                if (e != null) e.remove();
                botlar.remove(u);
            }
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        World yeniDunya = e.getPlayer().getWorld();
        String ad = yeniDunya.getName();
        if (!botCfg.contains("dunyalar." + ad)) return;
        if (aktifDunyalar.contains(ad) || bekleyenDunyalar.contains(ad)) return;

        bekleyenDunyalar.add(ad);
        e.getPlayer().sendMessage("§8[§eAnkaBot§8] §7Lobidesin! 30 saniye icinde baska oyuncu gelmezse §eAnkaBot §7oyunculariyla mac baslayacak!");

        new BukkitRunnable() {
            int sayac = 30;
            @Override
            public void run() {
                int oyuncuSayisi = yeniDunya.getPlayers().size();
                if (oyuncuSayisi == 0) {
                    bekleyenDunyalar.remove(ad);
                    dunyaBotlariniDurdur(ad);
                    cancel();
                    return;
                }
                if (oyuncuSayisi >= 2) {
                    bekleyenDunyalar.remove(ad);
                    cancel();
                    return;
                }
                // Eger oyuncu kendi basina maci erken baslattiysa (Survival olduysa)
                Player tekOyuncu = yeniDunya.getPlayers().get(0);
                if (tekOyuncu.getGameMode() == GameMode.SURVIVAL) {
                    bekleyenDunyalar.remove(ad);
                    dunyaBotlariniBaslat(ad);
                    cancel();
                    return;
                }
                if (sayac <= 0) {
                    bekleyenDunyalar.remove(ad);
                    tekOyuncu.sendMessage("§8[§eAnkaBot§8] §a30 saniye doldu! §eAnkaBot §aoyunculari ile mac baslatiliyor...");
                    boolean eskiOp = tekOyuncu.isOp();
                    try {
                        tekOyuncu.setOp(true);
                        tekOyuncu.performCommand("bw baslat");
                    } finally {
                        tekOyuncu.setOp(eskiOp);
                    }
                    dunyaBotlariniBaslat(ad);
                    cancel();
                    return;
                }
                sayac--;
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    private void botOlustur(Location loc, String takim, String dunya) {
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
        bot.getEquipment().setChestplate(renkliZirh(Material.LEATHER_CHESTPLATE, deriRenkBul(takim)));
        bot.getEquipment().setLeggings(renkliZirh(Material.LEATHER_LEGGINGS, deriRenkBul(takim)));
        bot.getEquipment().setBoots(renkliZirh(Material.LEATHER_BOOTS, deriRenkBul(takim)));
        bot.getEquipment().setItemInMainHand(new ItemStack(Material.STONE_SWORD));
        bot.getEquipment().setItemInOffHand(new ItemStack(yunBul(takim), 64));

        botlar.put(bot.getUniqueId(), new BotVeri(takim, dunya, loc.clone()));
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

                    if (bot.getWorld().getPlayers().isEmpty() && aktifDunyalar.contains(veri.dunya)) {
                        dunyaBotlariniDurdur(veri.dunya);
                        continue;
                    }

                    LivingEntity hedef = null;
                    double enYakin = 40.0;

                    for (Entity e : bot.getNearbyEntities(40, 20, 40)) {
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
                        if (b.getType() == Material.AIR && bot.getLocation().getY() > 40) {
                            b.setType(yunBul(veri.takim));
                            bot.swingOffHand();
                        }

                        if (enYakin <= 3.2 && tick % 2 == 0) {
                            bot.swingMainHand();
                            hedef.damage(4.0, bot);
                            hedef.setVelocity(yon.multiply(0.45).setY(0.28));
                        }
                    }

                    if (tick % 4 == 0) {
                        String takimOnEk = yatakOnEkBul(veri.takim);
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
        BotVeri veri = botlar.remove(e.getEntity().getUniqueId());
        if (veri == null) return;
        e.getDrops().clear();
        e.setDroppedExp(0);

        if (aktifDunyalar.contains(veri.dunya)) {
            boolean yatakDuruyor = false;
            String onEk = yatakOnEkBul(veri.takim);
            for (int x = -15; x <= 15; x++) {
                for (int y = -5; y <= 5; y++) {
                    for (int z = -15; z <= 15; z++) {
                        Block b = veri.dogus.clone().add(x, y, z).getBlock();
                        if (b.getBlockData() instanceof Bed && b.getType().name().startsWith(onEk)) {
                            yatakDuruyor = true;
                            break;
                        }
                    }
                }
            }
            if (yatakDuruyor) {
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (aktifDunyalar.contains(veri.dunya)) botOlustur(veri.dogus, veri.takim, veri.dunya);
                }, 100L);
            }
        }
    }

    static class BotVeri {
        String takim, dunya;
        Location dogus;
        BotVeri(String takim, String dunya, Location dogus) { this.takim = takim; this.dunya = dunya; this.dogus = dogus; }
    }
}
