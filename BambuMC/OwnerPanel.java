package mc.bambu;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.scheduler.BukkitRunnable;
import me.neznamy.tab.api.TabAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

final class OwnerPanel implements Listener {
    private final BambuMC plugin;
    private final PrintShop shop;
    private final Set<UUID> frozen=new HashSet<>();
    private boolean aura,disco;
    private Inventory menu;
    private int phase;
    private static final String COLORS="c6eab9d";
    private record Button(Material icon,String name,String command) {}
    private static final List<Button> actions=List.of(
        new Button(Material.GOLDEN_HELMET,"Sigma aura","sigma"),
        new Button(Material.SUNFLOWER,"Free spin","wheel"),
        new Button(Material.GOLD_BLOCK,"Force jackpot","wheel jackpot"),
        new Button(Material.EMERALD,"Rain 100 coins","raincoins 100"),
        new Button(Material.DIAMOND,"Show print stats","flex"),
        new Button(Material.JUKEBOX,"Spawn disco","disco"),
        new Button(Material.OAK_BOAT,"Instant finish or Benchy","instantprint"),
        new Button(Material.BEACON,"Mega Benchy","megaprint benchy"),
        new Button(Material.PINK_DYE,"Rainbow vase","rainbowprint vase"),
        new Button(Material.HOPPER,"Run idle printers","printall"),
        new Button(Material.FEATHER,"Toggle flight","essentials:fly"),
        new Button(Material.TOTEM_OF_UNDYING,"Toggle god mode","essentials:god"),
        new Button(Material.ENDER_EYE,"Toggle vanish","essentials:vanish"),
        new Button(Material.SUGAR,"Speed 5","essentials:speed 5"),
        new Button(Material.NAME_TAG,"Nickname","?nick <name>"),
        new Button(Material.BELL,"Broadcast","?broadcast <message>"),
        new Button(Material.EXPERIENCE_BOTTLE,"Grant points","?givepoints <player> <amount>"),
        new Button(Material.ICE,"Freeze or thaw","?freeze <player>")
    );

    static boolean owner(Player p) {return PrintShop.OWNER.equals(p.getUniqueId());}

    OwnerPanel(BambuMC plugin,PrintShop shop) {
        this.plugin=plugin;
        this.shop=shop;
        Bukkit.getPluginManager().registerEvents(this,plugin);
        Bukkit.getScheduler().runTaskTimer(plugin,this::effects,10,6);
    }

    @EventHandler public void join(PlayerJoinEvent event) {
        Player p=event.getPlayer();
        if(!owner(p)) return;
        event.joinMessage(Component.text("Σ OWNER  •  "+p.getName()+" joined BambuMC",NamedTextColor.GOLD));
        for(Player listener:Bukkit.getOnlinePlayers())
            listener.playSound(listener.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.45f,1.4f);
        p.sendMessage("§6/admin §f• Owner controls");
    }

    private void effects() {
        Player p=Bukkit.getPlayer(PrintShop.OWNER);
        if(p==null) return;
        phase=(phase+1)%COLORS.length();
        var api=TabAPI.getInstance();
        var tab=api.getPlayer(p.getUniqueId());
        if(tab!=null) {
            if(!"owner".equals(tab.getGroup())) tab.setTemporaryGroup("owner");
            StringBuilder prefix=new StringBuilder();
            String label="[Σ OWNER]";
            for(int i=0;i<label.length();i++)
                prefix.append('&').append(COLORS.charAt((phase+i)%COLORS.length())).append(label.charAt(i));
            prefix.append(" &6");
            if(api.getNameTagManager()!=null) api.getNameTagManager().setPrefix(tab,prefix.toString());
            if(api.getTabListFormatManager()!=null) api.getTabListFormatManager().setPrefix(tab,prefix.toString());
        }
        if(p.hasMetadata("vanished") && p.getMetadata("vanished").stream().anyMatch(v->v.asBoolean())) return;
        var gold=new Particle.DustOptions(Color.fromRGB(0xffcb35),.85f);
        for(int i=0;i<12;i++) {
            double angle=i*Math.PI/6;
            Location point=p.getEyeLocation().add(.32*Math.cos(angle),.54+.13*(i%2),.32*Math.sin(angle));
            p.getWorld().spawnParticle(Particle.DUST,point,1,0,0,0,0,gold);
        }
        if(aura) p.getWorld().spawnParticle(Particle.END_ROD,p.getLocation().add(0,1,0),12,.45,.7,.45,.025);
        if(disco) {
            World world=Bukkit.getWorlds().getFirst();
            Location spawn=world.getSpawnLocation();
            for(int i=0;i<18;i++) {
                double angle=i*Math.PI/9+phase*.2;
                var tint=new Particle.DustOptions(Color.fromRGB(java.awt.Color.HSBtoRGB(i/18f,1,1)&0xffffff),2);
                world.spawnParticle(Particle.DUST,spawn.clone().add(8*Math.cos(angle),2+Math.sin(angle*3),8*Math.sin(angle)),10,.4,1,.4,0,tint);
            }
        }
    }

    private void open(Player p) {
        Inventory next=Bukkit.createInventory(null,36,Component.text("Σ OWNER • Printer control"));
        for(int i=0;i<actions.size();i++) {
            Button action=actions.get(i);
            ItemStack item=new ItemStack(action.icon());
            var meta=item.getItemMeta();
            meta.displayName(Component.text(action.name(),NamedTextColor.GOLD));
            item.setItemMeta(meta);
            next.setItem(i,item);
        }
        for(int i=0;i<8;i++) {
            ItemStack item=new ItemStack(Material.ANVIL);
            var meta=item.getItemMeta();
            meta.displayName(Component.text(shop.bayTitle(i)));
            meta.lore(List.of(Component.text("Left: visit • Right: finish • Shift-right: reset")));
            item.setItemMeta(meta);
            next.setItem(27+i,item);
        }
        p.openInventory(next);
        menu=next;
    }

    @EventHandler public void click(InventoryClickEvent e) {
        if(menu==null || e.getView().getTopInventory()!=menu) return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p) || !owner(p)) return;
        int slot=e.getRawSlot();
        if(slot<0 || slot>=35 || slot>=actions.size() && slot<27) return;
        boolean right=e.isRightClick(),shift=e.isShiftClick();
        UUID expected=slot>=27?shop.bayOwner(slot-27):null;
        Inventory current=menu;
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline() || menu!=current) return;
            p.closeInventory();
            if(slot>=27) {
                if(!Objects.equals(expected,shop.bayOwner(slot-27))) {p.sendMessage("Bay changed. Reopen /admin.");return;}
                shop.controlBay(p,slot-27,!right?"visit":shift?"reset":"finish");
                return;
            }
            String command=actions.get(slot).command();
            if(command.startsWith("?")) p.sendMessage(Component.text("/"+command.substring(1)).clickEvent(
                net.kyori.adventure.text.event.ClickEvent.suggestCommand("/"+command.substring(1).split(" ")[0]+" ")));
            else p.performCommand(command);
        });
    }
    @EventHandler public void close(InventoryCloseEvent e) {if(e.getInventory()==menu) menu=null;}
    @EventHandler public void drag(InventoryDragEvent e) {if(menu!=null && e.getView().getTopInventory()==menu) e.setCancelled(true);}
    @EventHandler public void move(PlayerMoveEvent e) {
        if(frozen.contains(e.getPlayer().getUniqueId()) && e.hasChangedPosition()) e.setCancelled(true);
    }
    @EventHandler public void leave(PlayerQuitEvent e) {
        frozen.remove(e.getPlayer().getUniqueId());
        if(owner(e.getPlayer())) {aura=false;disco=false;frozen.clear();}
    }
    void run(Player p,String command,String[] args) {
        if(!owner(p)) {p.sendMessage("Owner only.");return;}
        switch(command) {
            case "admin" -> open(p);
            case "sigma" -> {
                aura=!aura;
                if(aura) p.getWorld().strikeLightningEffect(p.getLocation());
                p.sendMessage("Sigma aura "+(aura?"on":"off"));
            }
            case "disco" -> {disco=!disco;p.sendMessage("Spawn disco "+(disco?"on":"off"));}
            case "freeze" -> {
                Player target=args.length==1?Bukkit.getPlayerExact(args[0]):null;
                if(target==null || owner(target)) {p.sendMessage("/freeze <other online player>");return;}
                boolean lock=frozen.add(target.getUniqueId());
                if(!lock) frozen.remove(target.getUniqueId());
                target.sendMessage(lock?"Movement frozen by owner.":"Movement restored.");
                p.sendMessage(target.getName()+(lock?" frozen":" released"));
            }
            default -> shop.ownerAction(p,command,args);
        }
    }
}
