package mc.bambu;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public final class BambuMC extends JavaPlugin implements Listener {
    private record Stop(String name, Material icon, int x, int z, String task, int targetX, int targetZ, int y) {}
    private static final Stop[] stops = {
        new Stop("P3C", Material.ORANGE_CONCRETE, 600, 44, "Stand on the orange dock light.",572,17,226),
        new Stop("H3C", Material.CYAN_CONCRETE, -600, 44, "Find the purple dock light.",-544,17,226),
        new Stop("A2L", Material.BAMBOO_PLANKS, 0, 567, "Climb the colour spiral to the lit finish.",10,614,244),
        new Stop("P2S", Material.PRISMARINE, 0, -549, "Follow the ice to the fan.",0,-624,224),
        new Stop("AMS reels",Material.ORANGE_WOOL,370,0,"Walk through the four reels.",0,0,0),
        new Stop("Cooling pools",Material.WATER_BUCKET,-370,0,"Follow the white causeway.",0,0,0),
        new Stop("Bamboo lookout",Material.BAMBOO,0,349,"Take the spiral stairs.",0,0,0),
        new Stop("Layer canyon",Material.TERRACOTTA,0,-352,"Explore the terracotta ridges.",0,0,0)
    };
    private final Map<UUID,Long> travel = new HashMap<>();
    private final Map<UUID,Long> reports = new HashMap<>();
    private final Set<UUID> pending = new HashSet<>();
    private final Map<UUID,Inventory> menus = new HashMap<>();
    private NamespacedKey stamps;
    private World world;
    private boolean ready;

    @Override public void onEnable() {
        world = Bukkit.getWorlds().getFirst();
        stamps = new NamespacedKey(this,"stamps");
        Bukkit.getPluginManager().registerEvents(this,this);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!ready) {
                var objective = Bukkit.getScoreboardManager().getMainScoreboard().getObjective("bambuBuilt");
                ready = objective != null && objective.getScore("#map").getScore()==2;
                if (ready) getLogger().info("All workshops open");
            }
            if (ready) for (Player player : world.getPlayers()) checkCourse(player);
        }, 1L, 5L);
    }

    private boolean inside(Location l) {
        if (!world.equals(l.getWorld()) || l.getY()<210) return false;
        int x=Math.abs(l.getBlockX()), z=Math.abs(l.getBlockZ());
        return Math.max(x,z)<=690 && Math.min(x,z)<=92;
    }

    private void hub(Player player) {
        player.setFallDistance(0);
        player.teleportAsync(new Location(world,0.5,224,-19.5,0,0));
    }

    private int progress(Player p) {
        return p.getPersistentDataContainer().getOrDefault(stamps,PersistentDataType.INTEGER,0);
    }

    private void checkCourse(Player p) {
        Location l=p.getLocation();
        if (!inside(l) || p.getGameMode()!=GameMode.SURVIVAL) return;
        if (l.getY()<218 && p.getVelocity().getY()<0) {
            hub(p);
            return;
        }
        int bits=progress(p);
        for (int i=0;i<4;i++) {
            Stop s=stops[i];
            if ((bits & (1<<i))!=0 || Math.abs(l.getX()-s.targetX-.5)>2 ||
                Math.abs(l.getZ()-s.targetZ-.5)>2 || Math.abs(l.getY()-s.y)>.6) continue;
            bits |= 1<<i;
            p.getPersistentDataContainer().set(stamps,PersistentDataType.INTEGER,bits);
            p.playSound(l,Sound.ENTITY_PLAYER_LEVELUP,1,1);
            p.sendMessage("§a"+s.name+" complete • "+Integer.bitCount(bits)+"/4");
            if (bits==15) {
                ItemStack prize=new ItemStack(Material.COMPASS);
                ItemMeta meta=prize.getItemMeta();
                meta.displayName(Component.text("BambuMC • First Print",NamedTextColor.GREEN));
                prize.setItemMeta(meta);
                p.getInventory().addItem(prize).values().forEach(item->world.dropItemNaturally(l,item));
                Bukkit.broadcast(Component.text(p.getName()+" finished all four printer challenges!",NamedTextColor.GREEN));
            }
        }
    }

    private void menu(Player p) {
        Inventory inv=Bukkit.createInventory(null,27,Component.text("BambuMC • Printer directory"));
        for(int i=0;i<stops.length;i++) {
            Stop s=stops[i];
            ItemStack item=new ItemStack(s.icon);
            ItemMeta meta=item.getItemMeta();
            boolean done=(progress(p)&(1<<i))!=0;
            meta.displayName(Component.text(s.name+(done?" ✓":""),NamedTextColor.GREEN));
            meta.lore(List.of(Component.text(s.task),Component.text("X "+s.x+"   Z "+s.z,NamedTextColor.GRAY)));
            item.setItemMeta(meta);
            inv.setItem(i<4?1+2*i:10+2*(i-4),item);
        }
        ItemStack surface=new ItemStack(Material.GRASS_BLOCK);
        ItemMeta surfaceMeta=surface.getItemMeta();
        surfaceMeta.displayName(Component.text("Survival • random landing",NamedTextColor.GREEN));
        surfaceMeta.lore(List.of(Component.text("Build on the surface. Use /spawn to return.")));
        surface.setItemMeta(surfaceMeta);
        inv.setItem(22,surface);
        p.openInventory(inv);
        menus.put(p.getUniqueId(),inv);
    }

    @EventHandler public void click(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || e.getView().getTopInventory()!=menus.get(p.getUniqueId())) return;
        e.setCancelled(true);
        int slot=e.getRawSlot();
        if (!List.of(1,3,5,7,10,12,14,16,22).contains(slot)) return;
        Bukkit.getScheduler().runTask(this,()->{
            if (!p.isOnline() || menus.get(p.getUniqueId())!=e.getView().getTopInventory()) return;
            p.closeInventory();
            if (!canTravel(p)) return;
            if (slot==22) { surface(p,8); return; }
            Stop s=stops[slot<9?(slot-1)/2:4+(slot-10)/2];
            p.teleportAsync(new Location(world,s.x+.5,224,s.z+.5,s.z==567?0:180,0));
            p.sendMessage("§a"+s.name+" §f"+s.task);
        });
    }

    @EventHandler public void drag(InventoryDragEvent e) {
        if (menus.get(e.getWhoClicked().getUniqueId())==e.getView().getTopInventory()) e.setCancelled(true);
    }
    @EventHandler public void close(InventoryCloseEvent e) {
        menus.remove(e.getPlayer().getUniqueId(),e.getInventory());
    }
    @EventHandler public void quit(PlayerQuitEvent e) {
        travel.remove(e.getPlayer().getUniqueId());
    }

    private boolean canTravel(Player p) {
        UUID id=p.getUniqueId();
        long now=System.currentTimeMillis();
        if (pending.contains(id) || travel.getOrDefault(id,0L)>now) {
            p.sendMessage("§7Wait a few seconds before travelling again.");
            return false;
        }
        travel.put(id,now+5000);
        return true;
    }

    private void surface(Player p,int tries) {
        UUID id=p.getUniqueId();
        if (tries==0) {
            pending.remove(id);
            p.sendMessage("No dry landing found. Try /survival again.");
            return;
        }
        pending.add(id);
        int x=ThreadLocalRandom.current().nextInt(820,1500)*(Math.random()<.5?-1:1);
        int z=ThreadLocalRandom.current().nextInt(-1300,1301);
        world.getChunkAtAsync(x>>4,z>>4).whenComplete((chunk,error)->Bukkit.getScheduler().runTask(this,()->{
            pending.remove(id);
            if (!p.isOnline() || error!=null) return;
            Block floor=world.getHighestBlockAt(x,z);
            if (!Set.of(Material.GRASS_BLOCK,Material.SAND,Material.STONE,Material.DIRT,Material.GRAVEL,
                Material.PODZOL,Material.RED_SAND,Material.TERRACOTTA).contains(floor.getType())
                || !world.getWorldBorder().isInside(floor.getLocation())) {
                surface(p,tries-1);
                return;
            }
            p.setFallDistance(0);
            p.teleportAsync(floor.getLocation().add(.5,1,.5));
            p.sendMessage("§aSurvival §f• /spawn returns to the printer");
        }));
    }

    @Override public boolean onCommand(CommandSender sender,Command cmd,String label,String[] args) {
        if (!(sender instanceof Player p)) return true;
        switch(cmd.getName()) {
            case "spawn" -> { if(canTravel(p)) hub(p); }
            case "survival" -> { if(canTravel(p)) surface(p,8); }
            case "print" -> menu(p);
            case "rules" -> p.sendMessage("Respect other players. No griefing, cheating, harassment or spam. Use /report <player> <reason>.");
            case "report" -> {
                if (args.length<2) { p.sendMessage("/report <player> <reason>"); return true; }
                long now=System.currentTimeMillis();
                reports.values().removeIf(expiry->expiry<=now);
                if(reports.putIfAbsent(p.getUniqueId(),now+60000)!=null) {
                    p.sendMessage("One report per minute."); return true;
                }
                String report="[Report] "+p.getName()+" • "+String.join(" ",args);
                getLogger().info(report);
                for(Player staff:Bukkit.getOnlinePlayers()) if(staff.hasPermission("bambu.staff")) staff.sendMessage(Component.text(report));
                p.sendMessage("Report recorded.");
            }
        }
        return true;
    }

    @EventHandler public void join(PlayerJoinEvent e) {
        Player p=e.getPlayer();
        if(!ready) { p.kick(Component.text("BambuMC is building the workshops. Rejoin shortly.")); return; }
        if (!p.hasPlayedBefore()) hub(p);
        p.sendMessage("§aBambuMC §f• /print for challenges • /survival to build • /rules");
    }

    @EventHandler public void interact(PlayerInteractEvent e) {
        Block block=e.getClickedBlock();
        if (block==null || !inside(block.getLocation())) return;
        switch(block.getType()) {
            case CRAFTING_TABLE, STONECUTTER, SMITHING_TABLE, LOOM, CARTOGRAPHY_TABLE,
                 GRINDSTONE, ENDER_CHEST -> { }
            default -> e.setCancelled(true);
        }
    }
    @EventHandler public void place(BlockPlaceEvent e) { if(inside(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler public void breakBlock(BlockBreakEvent e) { if(inside(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler public void burn(BlockBurnEvent e) { if(inside(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler public void ignite(BlockIgniteEvent e) { if(inside(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler public void pour(PlayerBucketEmptyEvent e) { if(inside(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler public void fill(PlayerBucketFillEvent e) { if(inside(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler public void explode(EntityExplodeEvent e) { e.blockList().removeIf(b->inside(b.getLocation())); }
    @EventHandler public void explode(BlockExplodeEvent e) { e.blockList().removeIf(b->inside(b.getLocation())); }
    @EventHandler public void change(EntityChangeBlockEvent e) { if(inside(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler public void spawn(CreatureSpawnEvent e) { if(inside(e.getLocation())) e.setCancelled(true); }
    @EventHandler public void damage(EntityDamageEvent e) {
        if(e.getEntity() instanceof Player && inside(e.getEntity().getLocation())) e.setCancelled(true);
    }
}
