package mc.bambu;

import com.earth2me.essentials.Essentials;
import me.neznamy.tab.api.TabAPI;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import static mc.bambu.Models.*;

final class PrintShop implements Listener {
    static final UUID OWNER=UUID.fromString("c3976162-aab5-4cc6-85ad-70ae0ac5149b");
    private static final List<String> names=List.of("benchy","gear","vase","duck","custom","panda","lighthouse","spool","cactus","camera");
    static final int INSTANT=100;
    static final int REWARD=10;
    private static final int[] slots={10,11,12,13,14,16,20,22,24,31};
    private static final int[] options={10,11,12,13,14,15,16,22};
    private static final String[] actions={"factory","factory print","factory status","filament","market","daily","maker","print"};
    private static final int[] awards={5,10,15,20,10,15,25,10};
    private static final List<Material> wheelColors=List.of(Material.LIME_CONCRETE,Material.CYAN_CONCRETE,
        Material.ORANGE_CONCRETE,Material.MAGENTA_CONCRETE,Material.RED_CONCRETE,
        Material.BLUE_CONCRETE,Material.YELLOW_CONCRETE,Material.PURPLE_CONCRETE);
    private final BambuMC plugin;
    private final World world;
    private final Economy economy;
    private final Essentials essentials;
    private final Path file;
    private int rotation;
    private final Queue<Job> recovering=new ArrayDeque<>();
    private int warming;
    private final Records ledger;
    final Tycoon tycoon;
    private final Map<UUID,Job> active=new LinkedHashMap<>();
    private final Map<UUID,Inventory> menus=new HashMap<>();
    private final Map<UUID,Integer> points=new ConcurrentHashMap<>();
    private final Map<UUID,String> balances=new ConcurrentHashMap<>();
    private final Map<Chunk,Integer> tickets=new HashMap<>();
    private boolean spinning;
    private int nextBay;
    private boolean started,restoring;

    PrintShop(BambuMC plugin,World world) {
        this.plugin=plugin;
        this.world=world;
        economy=Objects.requireNonNull(Bukkit.getServicesManager().load(Economy.class));
        essentials=(Essentials)Bukkit.getPluginManager().getPlugin("Essentials");
        file=plugin.getDataFolder().toPath().resolve("prints.yml");
        ledger=new Records(file);
        tycoon=new Tycoon(plugin,world,this,economy);
        var tab=TabAPI.getInstance().getPlaceholderManager();
        tab.registerPlayerPlaceholder("%bm_rank%",500,p->rank(p.getUniqueId()));
        tab.registerPlayerPlaceholder("%bm_coins%",500,p->OWNER.equals(p.getUniqueId())?"∞":balances.getOrDefault(p.getUniqueId(),"0"));
        tab.registerPlayerPlaceholder("%bm_points%",500,p->String.valueOf(score(p.getUniqueId())));
        tab.registerPlayerPlaceholder("%bm_speed%",500,p->speed(p.getUniqueId()));
        Bukkit.getPluginManager().registerEvents(this,plugin);
        Bukkit.getScheduler().runTaskTimer(plugin,this::tick,1,2);
        Bukkit.getScheduler().runTaskTimer(plugin,()->{
            for(Player p:Bukkit.getOnlinePlayers()) {
                if(OwnerPanel.owner(p) && economy.getBalance(p)<10000000)
                    economy.depositPlayer(p,10000000-economy.getBalance(p));
                balances.put(p.getUniqueId(),String.format(Locale.ROOT,"%.2f",economy.getBalance(p)));
                points.put(p.getUniqueId(),ledger.getInt(p.getUniqueId()+".points"));
            }
        },1,20);
        plugin.getLogger().info("Print shop connected to TAB and "+economy.getName());
    }

    private void save(){ledger.flush();}
    boolean busyId(UUID id){return active.containsKey(id);}
    String latest(UUID id){return ledger.getString(id+".latestModel","design");}
    List<String> last(UUID id){return ledger.getStringList(id+".last");}
    boolean receive(UUID id,List<String> plan){
        if(plan.isEmpty() || ledger.contains(id+".gift"))return false;
        ledger.set(id+".gift",plan);
        save();return true;
    }
    int score(UUID id) {return points.getOrDefault(id,0);}
    private String rank(UUID id) {
        if(OWNER.equals(id)) return "Σ OWNER";
        String title=tycoon.titles.get(id);if(title!=null)return title;
        int n=score(id);
        return n>=INSTANT?"Master":n>=60?"Engineer":n>=20?"Maker":"Apprentice";
    }
    private String speed(UUID id) {
        return score(id)>=INSTANT?"Instant":String.format(Locale.ROOT,"%.1fx",1+score(id)/10.0);
    }

    private final class Job {
        final UUID id;
        final int bay,x,z;
        final String model;
        final boolean demo;
        final Set<Chunk> chunks=new HashSet<>();
        List<Voxel> plan;
        int cursor,ink;
        long lastEdit=System.currentTimeMillis();
        boolean instant,rainbow;
        Block head;

        Job(UUID id,int bay,String model,List<Voxel> plan,boolean demo) {
            this.id=id;
            this.bay=bay;
            this.model=model;
            this.plan=plan;
            this.demo=demo;
            x=bay>=8?District.x(bay-8):208+32*(bay%4);
            z=bay>=8?District.z(bay-8):136+48*(bay/4);
            if(!restoring)reserve();
        }
        void reserve(){
            for(int dx:new int[]{-9,0,9}) for(int dz:new int[]{-9,0,9})
                chunks.add(world.getChunkAt((x+dx)>>4,(z+dz)>>4));
            for(Chunk chunk:chunks)hold(chunk);
        }
        void clear() {
            for(int i=-8;i<=8;i++) for(int j=-8;j<=8;j++) for(int h=226;h<=242;h++) {
                Block b=world.getBlockAt(x+i,h,z+j);
                if(!b.isEmpty()) b.setType(Material.AIR,false);
            }
        }
        void change(Block b,boolean remove) {
            if(!printable(b.getX()-x,b.getY()-226,b.getZ()-z)) return;
            b.setType(remove?Material.AIR:palette.get(ink),false);
            lastEdit=System.currentTimeMillis();
        }
        List<Voxel> capture() {
            List<Voxel> result=new ArrayList<>();
            for(int h=0;h<15;h++) for(int j=-8;j<=8;j++) for(int i=-8;i<=8;i++) {
                Material m=world.getBlockAt(x+i,226+h,z+j).getType();
                if(palette.contains(m)) result.add(new Voxel(i,h,j,m));
            }
            return result;
        }
        void persist() {
            String key=id+".job.";
            ledger.set(key+"bay",bay);
            ledger.set(key+"model",model);
            ledger.set(key+"blocks",plan.stream().map(Voxel::encode).toList());
            save();
        }
        void advance(int budget) {
            Player p=Bukkit.getPlayer(id);
            if(plan==null) {
                if(System.currentTimeMillis()-lastEdit>300000) cancel(this);
                return;
            }
            if(head!=null) head.setType(Material.AIR,false);
            int count=instant||!rainbow && score(id)>=INSTANT?plan.size():rainbow?4:1+score(id)/10+(bay>=8?tycoon.boost(id):0);
            int end=Math.min(plan.size(),cursor+Math.min(count,budget));
            while(cursor<end) {
                Voxel v=plan.get(cursor++);
                world.getBlockAt(x+v.x(),226+v.y(),z+v.z()).setType(v.material(),false);
            }
            if(cursor==plan.size()) {finish(this);return;}
            Voxel last=plan.get(cursor-1);
            head=world.getBlockAt(x+last.x(),227+last.y(),z+last.z());
            head.setType(Material.GOLD_BLOCK,false);
            world.spawnParticle(Particle.END_ROD,head.getLocation().add(.5,.1,.5),2,.12,.04,.12,.01);
            if(cursor%3==0) world.playSound(head.getLocation(),Sound.BLOCK_NOTE_BLOCK_HAT,.22f,1.7f);
            if(p!=null) p.sendActionBar(Component.text("Bay "+(bay+1)+" • "+model+" • Layer "+(last.y()+1)+" • "+cursor*100/plan.size()+"%"));
        }
    }

    void start() {
        if(started) return;
        started=true;
        tycoon.start();
        restoring=true;
        for(String key:ledger.getKeys(false)) {
            UUID id=UUID.fromString(key);
            points.put(id,ledger.getInt(key+".points"));
            if(!ledger.contains(key+".job")) continue;
            var plan=ledger.getStringList(key+".job.blocks").stream().map(Voxel::decode).toList();
            Job job=new Job(id,ledger.getInt(key+".job.bay"),ledger.getString(key+".job.model"),plan,false);
            recovering.add(job);
            active.put(id,job);
        }
        restoring=false;
    }
    private void recover(Job job){
        warming++;
        var futures=new ArrayList<java.util.concurrent.CompletableFuture<Chunk>>();
        for(int x=(job.x-9)>>4;x<=(job.x+9)>>4;x++)
            for(int z=(job.z-9)>>4;z<=(job.z+9)>>4;z++)futures.add(world.getChunkAtAsync(x,z));
        java.util.concurrent.CompletableFuture.allOf(futures.toArray(java.util.concurrent.CompletableFuture[]::new))
            .whenComplete((result,error)->Bukkit.getScheduler().runTask(plugin,()->{
                warming--;
                if(active.get(job.id)!=job)return;
                if(error!=null){recovering.add(job);return;}
                job.reserve();
                job.clear();
            }));
    }
    private void tick() {
        if(!started || active.isEmpty())return;
        if(warming<2 && !recovering.isEmpty())recover(recovering.remove());
        var jobs=List.copyOf(active.values());
        int budget=6000;
        for(int i=0;i<jobs.size() && budget>0;i++){
            Job job=jobs.get(Math.floorMod(rotation++,jobs.size()));
            if(job.chunks.isEmpty())continue;
            int before=job.cursor;
            job.advance(budget);
            budget-=job.cursor-before;
        }
    }
    void hold(Chunk chunk){
        if(tickets.merge(chunk,1,Integer::sum)==1)chunk.addPluginChunkTicket(plugin);
    }
    void dropTicket(Chunk chunk){
        if(tickets.merge(chunk,-1,Integer::sum)==0){
            tickets.remove(chunk);
            chunk.removePluginChunkTicket(plugin);
        }
    }
    private void release(Job job) {
        active.remove(job.id);
        for(Chunk chunk:job.chunks)dropTicket(chunk);
    }
    private void finish(Job job) {
        if(job.demo) {
            plugin.getLogger().info("Demo finished "+job.model+" • "+job.cursor+" blocks");
        } else {
            String key=job.id+".points";
            int previous=ledger.getInt(key);
            int total=previous+REWARD;
            ledger.set(key,total);
            ledger.set(job.id+".completed",ledger.getInt(job.id+".completed")+1);
            ledger.set(job.id+".latestModel",job.model);
            ledger.set(job.id+".last",job.plan.stream().map(Voxel::encode).toList());
            ledger.set(job.id+".job",null);
            save();
            points.put(job.id,total);
            tycoon.finished(job.id,job.model,previous,job.bay>=8);
            Player p=Bukkit.getPlayer(job.id);
            if(p!=null) {
                restore(p);
                p.sendMessage("§aPrint complete! +10 points • "+total+" total • "+speed(job.id));
                if(previous<INSTANT && total>=INSTANT)tycoon.unlocked(p);
                p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
            }
        }
        release(job);
    }
    private void restore(Player p) {
        if(ledger.getBoolean(p.getUniqueId()+".creative")) {
            p.setGameMode(GameMode.SURVIVAL);
            p.setFallDistance(0);
            ledger.set(p.getUniqueId()+".creative",null);
            save();
        }
    }
    private void cancel(Job job) {
        job.clear();
        Player p=Bukkit.getPlayer(job.id);
        if(p!=null) {restore(p);p.sendMessage("Design session closed.");}
        release(job);
    }
    void shutdown() {
        tycoon.close();
        for(Player p:Bukkit.getOnlinePlayers()) restore(p);
        for(Job job:List.copyOf(active.values())) {
            if(job.plan==null) job.clear();
            release(job);
        }
    }
    private int available() {
        for(int n=0;n<8;n++) {
            int bay=(nextBay+n)%8;
            if(active.values().stream().noneMatch(j->j.bay==bay)) {
                nextBay=(bay+1)%8;
                return bay;
            }
        }
        return -1;
    }
    private void begin(Player p,String model,boolean instant) {begin(p,model,instant,false);}
    private void begin(Player p,String model,boolean instant,boolean personal) {
        UUID id=p.getUniqueId();
        if(active.containsKey(id)) {p.sendMessage("Your bay is busy. Use /print status.");return;}
        boolean replay=model.equals("again") || model.equals("gift");
        List<Voxel> stored=List.of();
        if(replay) {
            stored=ledger.getStringList(id+(model.equals("gift")?".gift":".last")).stream().map(Voxel::decode).toList();
            if(stored.isEmpty()) {p.sendMessage("No design stored in that slot.");return;}
        }
        if(!replay && !names.contains(model)) {p.sendMessage("/print benchy | gear | vase | duck | panda | lighthouse | spool | cactus | camera | custom");return;}
        if(personal && !tycoon.ready(p))return;
        int bay=personal?tycoon.bay(id):available();
        if(bay<0){p.sendMessage(personal?"Visit /factory to set up your printer.":"All eight printers are busy. Explore with /print visit or try again shortly.");return;}
        boolean custom=model.equals("custom");
        int price=replay||custom||model.equals("benchy")||OWNER.equals(id)?0:5;
        if(price>0 && !economy.has(p,price)) {p.sendMessage("You need 5 coins. Use /wheel or print a free Benchy.");return;}
        List<Voxel> plan=stored;
        if(!replay) plan=custom?null:Models.make(model);
        Job job=new Job(id,bay,model,plan,false);
        job.instant=instant;
        active.put(id,job);
        if(!p.teleport(new Location(world,job.x+.5,225,job.z+13.5,180,-12))) {release(job);return;}
        if(price>0 && !economy.withdrawPlayer(p,price).transactionSuccess()) {release(job);p.sendMessage("Payment declined.");return;}
        ledger.set(id+".creative",true);
        if(model.equals("gift")) ledger.set(id+".gift",null);
        if(custom) save(); else job.persist();
        job.clear();
        p.setGameMode(GameMode.CREATIVE);
        p.sendMessage("§aBay "+(bay+1)+" • "+model+" • "+speed(id));
        if(custom) p.sendMessage("Right-click to add • Left-click to erase • /ink cyan • /print submit • /print cancel");
    }
    private void submit(Player p,Job job) {
        List<Voxel> design=job.capture();
        if(design.size()<12) {p.sendMessage("Build at least 12 blocks on the grey bed.");return;}
        if(!p.teleport(new Location(world,job.x+.5,225,job.z+13.5,180,-12))) return;
        job.plan=design;
        job.persist();
        job.clear();
    }
    void demo() {
        if(!started || !active.isEmpty()) {plugin.getLogger().info("Demo needs empty bays and finished map");return;}
        for(int i=0;i<4;i++) {
            Job job=new Job(UUID.randomUUID(),i,names.get(i),Models.make(names.get(i)),true);
            job.clear();
            active.put(job.id,job);
        }
        plugin.getLogger().info("Four demonstration prints started");
    }

    private void drawWheel(int offset) {
        for(int x=-9;x<=9;x++) for(int y=-9;y<=9;y++) {
            double radius=Math.hypot(x,y);
            if(radius<2 || radius>9) continue;
            int segment=(int)Math.floor((Math.atan2(x,y)+Math.PI/8)*4/Math.PI);
            world.getBlockAt(256+x,235+y,206).setType(wheelColors.get(Math.floorMod(segment+offset,8)),false);
        }
    }
    private void wheel(Player p) {wheel(p,false);}
    private void wheel(Player p,boolean jackpot) {
        String key=p.getUniqueId()+".spin";
        long now=System.currentTimeMillis();
        long seconds=(ledger.getLong(key)-now+999)/1000;
        if(!OwnerPanel.owner(p) && seconds>0) {p.sendMessage("Next free spin in "+seconds+"s.");return;}
        if(spinning) {p.sendMessage("The wheel is turning. Try again in a moment.");return;}
        if(!p.teleport(new Location(world,256.5,224,190.5,0,-28))) return;
        spinning=true;
        int prize=jackpot?6:ThreadLocalRandom.current().nextInt(8);
        int coins=jackpot?10000:awards[prize];
        ledger.set(key,OwnerPanel.owner(p)?null:now+3600000);
        save();
        if(!economy.depositPlayer(p,coins).transactionSuccess()) {
            ledger.set(key,null);
            save();
            spinning=false;
            p.sendMessage("Payment failed. Your spin is still available.");
            return;
        }
        new BukkitRunnable() {
            int frame;
            @Override public void run() {
                drawWheel(prize+frame);
                world.playSound(new Location(world,256,235,206),Sound.BLOCK_NOTE_BLOCK_PLING,2,1+frame*.04f);
                if(frame++==16) {
                    spinning=false;
                    if(p.isOnline()) p.sendMessage("§6Wheel • +"+coins+" coins! Use /giftcoins <player> <amount>.");
                    cancel();
                }
            }
        }.runTaskTimer(plugin,0,4);
    }
    private void gift(Player p,String[] args) {
        if(args.length!=2 || !args[1].matches("[1-9][0-9]{0,6}")) {
            p.sendMessage("/giftcoins <online player> <positive whole coins>");return;
        }
        Player recipient=Bukkit.getPlayerExact(args[0]);
        if(recipient==null || recipient.equals(p)) {p.sendMessage("Choose another online player.");return;}
        BigDecimal amount=new BigDecimal(args[1]);
        if(OwnerPanel.owner(p)) {
            if(economy.depositPlayer(recipient,amount.doubleValue()).transactionSuccess()) {
                recipient.sendMessage("Owner gifted you "+amount+" coins.");
                p.sendMessage("Sent "+amount+" coins.");
            } else p.sendMessage("Gift declined.");
            return;
        }
        if(!economy.has(p,amount.doubleValue())) {p.sendMessage("Insufficient coins.");return;}
        try {
            essentials.getUser(p).payUser(essentials.getUser(recipient),amount);
        } catch(Exception e) {p.sendMessage("Transfer declined: "+e.getMessage());}
    }

    private void open(Player p) {
        Inventory inv=Bukkit.createInventory(null,36,Component.text("BambuMC • Choose a print"));
        Material[] icons={Material.OAK_BOAT,Material.COPPER_BLOCK,Material.FLOWER_POT,Material.YELLOW_DYE,
                Material.CRAFTING_TABLE,Material.COMPASS,Material.SUNFLOWER,Material.GOLD_INGOT,Material.MAP,Material.BLAST_FURNACE};
        String[] labels={"Benchy • Free","Gear • 5 coins","Fluted vase • 5 coins","Duck • 5 coins",
                "Custom design • Free","Visit the workshops","Hourly wheel","Wallet & speed","Visit print farm","Factory options"};
        for(int i=0;i<slots.length;i++) {
            ItemStack item=new ItemStack(icons[i]);
            ItemMeta meta=item.getItemMeta();
            meta.displayName(Component.text(labels[i]));
            if(i<5) meta.lore(List.of(Component.text("Finish to earn 10 points")));
            if(i==0)meta.lore(List.of(Component.text("Finish to earn 10 points"),Component.text("Right-click for more models • /print models")));
            if(i==9)meta.lore(List.of(Component.text(tycoon.access(p.getUniqueId())?"Optional • private printing and supplies":tycoon.remaining(p.getUniqueId()))));
            item.setItemMeta(meta);
            inv.setItem(slots[i],item);
        }
        p.openInventory(inv);
        menus.put(p.getUniqueId(),inv);
    }
    private void submenu(Player p,boolean personal,boolean factory) {
        Inventory inv=Bukkit.createInventory(null,factory?27:personal?54:45,Component.text(factory?"Factory options":personal?"Private printer":"More models • shared printers"));
        Material[] icons=factory?new Material[]{Material.BLAST_FURNACE,Material.CRAFTER,Material.COMPARATOR,Material.STRING,Material.EMERALD,Material.CHEST,Material.WRITABLE_BOOK,Material.ARROW}:
            new Material[]{Material.OAK_BOAT,Material.COPPER_BLOCK,Material.FLOWER_POT,Material.YELLOW_DYE,Material.CRAFTING_TABLE,Material.BAMBOO,Material.LANTERN,Material.CYAN_WOOL,Material.CACTUS,Material.SPYGLASS,Material.ARROW};
        String[] labels={"Claim or visit factory","Private printer","Factory status","Filament","Market","Daily supplies","Commands","Back to /print"};
        for(int i=0;i<icons.length;i++){
            ItemStack item=new ItemStack(icons[i]);
            var meta=item.getItemMeta();
            String label=factory?labels[i]:i==names.size()?"Back":names.get(i)+(i==0||i==4?" • Free":" • 5 coins");
            meta.displayName(Component.text(label));
            item.setItemMeta(meta);
            inv.setItem(factory?options[i]:i==names.size()?31:10+i/5*9+i%5,item);
        }
        p.openInventory(inv);menus.put(p.getUniqueId(),inv);
    }
    void personal(Player p,String model){
        if(model.isEmpty())submenu(p,true,false);
        else begin(p,model,false,true);
    }
    private void status(Player p) {
        UUID id=p.getUniqueId();
        Job job=active.get(id);
        p.sendMessage("§a"+rank(id)+" • "+score(id)+" points • "+speed(id)+" • "+economy.getBalance(p)+" coins");
        if(!tycoon.access(id))tycoon.progress(p);
        if(job!=null) p.sendMessage("Bay "+(job.bay+1)+" • "+(job.plan==null?"Editing • /print submit":job.cursor+"/"+job.plan.size()));
    }
    void command(Player p,String command,String[] args) {
        if(!started) {p.sendMessage("The print farm is warming up.");return;}
        UUID id=p.getUniqueId();
        Job job=active.get(id);
        String arg=args.length==0?"":args[0].toLowerCase(Locale.ROOT);
        if(command.equals("instantprint")) {
            if(!OWNER.equals(id)) {p.sendMessage("Earn 100 points for automatic instant prints.");return;}
            if(arg.matches("[1-8]")) controlBay(p,Integer.parseInt(arg)-1,"finish");
            else if(job==null) begin(p,arg.isEmpty()?"benchy":arg,true);
            else {
                job.instant=true;
                if(job.plan==null) submit(p,job);
            }
            return;
        }
        if(job!=null) {
            if(job.plan==null && command.equals("ink")) {
                for(int i=0;i<palette.size();i++) if(palette.get(i).name().equalsIgnoreCase(arg+"_concrete")) {
                    job.ink=i;p.sendMessage("Filament: "+arg);return;
                }
                p.sendMessage("/ink lime | cyan | orange | magenta | yellow | white | black | red | blue");
            } else if(job.plan==null && arg.equals("submit")) submit(p,job);
            else if(job.plan==null && arg.equals("cancel")) cancel(job);
            else status(p);
            return;
        }
        switch(command) {
            case "wheel" -> wheel(p,OwnerPanel.owner(p) && arg.equals("jackpot"));
            case "giftcoins" -> gift(p,args);
            case "giftprint" -> {
                var last=ledger.getStringList(id+".last");
                Player to=args.length==1?Bukkit.getPlayerExact(args[0]):null;
                if(to==null || to==p || last.isEmpty()) {
                    p.sendMessage("Complete a print, then use /giftprint <other online player>.");return;
                }
                String slot=to.getUniqueId()+".gift";
                if(ledger.contains(slot)) {p.sendMessage("Their gift slot is full.");return;}
                ledger.set(slot,last);
                save();
                p.sendMessage("Design sent to "+to.getName());
                to.sendMessage("§a"+p.getName()+" sent a design. Use /print gift or /print decline.");
            }
            case "coins" -> status(p);
            case "ink" -> p.sendMessage("Start /print custom first.");
            default -> {
                switch(arg) {
                    case "" -> open(p);
                    case "visit" -> plugin.menu(p);
                    case "models" -> submenu(p,false,false);
                    case "farm" -> p.teleport(new Location(world,256.5,224,158.5,180,0));
                    case "status" -> status(p);
                    case "decline" -> {
                        ledger.set(id+".gift",null);
                        save();
                        p.sendMessage("Gift slot cleared.");
                    }
                    default -> begin(p,arg,false);
                }
            }
        }
    }

    private boolean busy(Player p) {return active.containsKey(p.getUniqueId());}
    @EventHandler public void clicked(InventoryClickEvent e) {
        if(!(e.getWhoClicked() instanceof Player p)) return;
        if(busy(p)) {e.setCancelled(true);return;}
        Inventory inv=menus.get(p.getUniqueId());
        if(inv==null || inv!=e.getView().getTopInventory()) return;
        e.setCancelled(true);
        int slot=e.getRawSlot(),size=inv.getSize();
        if(slot<0||slot>=size||inv.getItem(slot)==null)return;
        boolean more=e.isRightClick();
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||menus.get(p.getUniqueId())!=inv||busy(p))return;
            p.closeInventory();
            if(size==27){
                for(int i=0;i<options.length;i++)if(slot==options[i]){
                    if(i==7){open(p);return;}
                    String[] parts=actions[i].split(" ");
                    tycoon.command(p,parts[0],Arrays.copyOfRange(parts,1,parts.length));return;
                }
                return;
            }
            if(size!=36){
                if(slot==31){if(size==54)submenu(p,false,true);else open(p);return;}
                for(int i=0;i<names.size();i++)if(slot==10+i/5*9+i%5)begin(p,names.get(i),false,size==54);
                return;
            }
            for(int i=0;i<slots.length;i++)if(slots[i]==slot){
                if(i==0 && more)submenu(p,false,false);
                else if(i<5)begin(p,names.get(i),false);
                else if(i==5)plugin.menu(p);
                else if(i==6)wheel(p);
                else if(i==7)status(p);
                else if(i==8)command(p,"print",new String[]{"farm"});
                else if(tycoon.access(p.getUniqueId()))submenu(p,false,true);
                else tycoon.progress(p);
                return;
            }
        });
    }
    @EventHandler public void close(InventoryCloseEvent e) {menus.remove(e.getPlayer().getUniqueId(),e.getInventory());}
    @EventHandler public void drag(InventoryDragEvent e) {
        if(active.containsKey(e.getWhoClicked().getUniqueId()) || menus.get(e.getWhoClicked().getUniqueId())==e.getView().getTopInventory()) e.setCancelled(true);
    }
    @EventHandler public void creative(InventoryCreativeEvent e) {if(active.containsKey(e.getWhoClicked().getUniqueId())) e.setCancelled(true);}
    @EventHandler public void drop(PlayerDropItemEvent e) {if(busy(e.getPlayer())) e.setCancelled(true);}
    @EventHandler public void swap(PlayerSwapHandItemsEvent e) {if(busy(e.getPlayer())) e.setCancelled(true);}
    @EventHandler public void pickup(EntityPickupItemEvent e) {if(e.getEntity() instanceof Player p && busy(p)) e.setCancelled(true);}
    @EventHandler public void entity(PlayerInteractEntityEvent e) {if(busy(e.getPlayer())) e.setCancelled(true);}
    @EventHandler public void attack(EntityDamageByEntityEvent e) {if(e.getDamager() instanceof Player p && busy(p)) e.setCancelled(true);}
    @EventHandler public void restrict(PlayerCommandPreprocessEvent e) {
        if(!OwnerPanel.owner(e.getPlayer()) && busy(e.getPlayer()) && !Set.of("/print","/ink","/instantprint","/coins").contains(e.getMessage().split(" ")[0].toLowerCase(Locale.ROOT))) {
            e.setCancelled(true);
            e.getPlayer().sendMessage("Finish the print first. Use /print cancel to exit an editor.");
        }
    }
    @EventHandler public void teleport(PlayerTeleportEvent e) {
        Job job=active.get(e.getPlayer().getUniqueId());
        if(OwnerPanel.owner(e.getPlayer()) || job==null || e.getPlayer().getGameMode()!=GameMode.CREATIVE) return;
        Location target=e.getTo();
        if(target.getWorld()!=world || Math.abs(target.getX()-job.x-.5)>11 ||
            target.getZ()<job.z-10 || target.getZ()>job.z+15 || target.getY()<224 || target.getY()>247) e.setCancelled(true);
    }
    @EventHandler public void move(PlayerMoveEvent e) {
        Job job=active.get(e.getPlayer().getUniqueId());
        if(OwnerPanel.owner(e.getPlayer()) || job==null || e instanceof PlayerTeleportEvent || e.getPlayer().getGameMode()!=GameMode.CREATIVE) return;
        Location l=e.getTo();
        if(l.getWorld()!=world||Math.abs(l.getX()-job.x-.5)>11 || l.getZ()<job.z-10 || l.getZ()>job.z+15 || l.getY()>247 || l.getY()<224
                || (job.plan!=null && l.getZ()<job.z+10)) e.setCancelled(true);
    }
    @EventHandler public void interact(PlayerInteractEvent e) {
        Player p=e.getPlayer();
        Job job=active.get(p.getUniqueId());
        Block b=e.getClickedBlock();
        if(job==null || OwnerPanel.owner(p) && job.plan!=null) {
            if(started && b!=null && b.getWorld()==world && b.getX()==256 && ((b.getZ()==205 && b.getY()==235) || (b.getZ()==201 && b.getY()==225)) &&
                    e.getAction()==Action.RIGHT_CLICK_BLOCK && e.getHand()==EquipmentSlot.HAND) {e.setCancelled(true);wheel(p);}
            return;
        }
        e.setCancelled(true);
        if(job.plan!=null || b==null || b.getWorld()!=world || e.getHand()!=EquipmentSlot.HAND) return;
        if(e.getAction()==Action.LEFT_CLICK_BLOCK) job.change(b,true);
        if(e.getAction()==Action.RIGHT_CLICK_BLOCK) job.change(b.getRelative(e.getBlockFace()),false);
    }
    @EventHandler public void quit(PlayerQuitEvent e) {
        Player p=e.getPlayer();
        Job job=active.get(p.getUniqueId());
        if(job!=null && job.plan==null) cancel(job);
        restore(p);
        balances.remove(p.getUniqueId());
    }
    @EventHandler public void login(PlayerJoinEvent e) {
        Player p=e.getPlayer();
        restore(p);
        points.put(p.getUniqueId(),ledger.getInt(p.getUniqueId()+".points"));
    }
    private Job bayJob(int bay) {
        return active.values().stream().filter(j->j.bay==bay).findFirst().orElse(null);
    }
    UUID bayOwner(int bay) {
        Job job=bayJob(bay);
        return job==null?null:job.id;
    }
    String bayTitle(int bay) {
        Job j=bayJob(bay);
        return "Bay "+(bay+1)+" • "+(j==null?"Idle":j.model+" • "+(j.demo?"Show":Bukkit.getOfflinePlayer(j.id).getName()));
    }
    void controlBay(Player p,int bay,String action) {
        if(!OwnerPanel.owner(p) || bay<0 || bay>=8) return;
        Job j=bayJob(bay);
        if(action.equals("visit")) {
            p.teleport(new Location(world,208.5+32*(bay%4),225,149.5+48*(bay/4),180,-12));
        } else if(action.equals("finish")) {
            if(j==null || j.plan==null) {p.sendMessage("No submitted print here.");return;}
            j.instant=true;
        } else {
            if(j==null) {
                Job idle=new Job(UUID.randomUUID(),bay,"reset",List.of(),true);
                idle.clear();
                release(idle);
            } else {
                ledger.set(j.id+".job",null);
                save();
                cancel(j);
            }
            p.sendMessage("Bay "+(bay+1)+" reset.");
        }
    }
    private boolean megaRunning;
    private void mega(Player p,String name) {
        if(megaRunning) {p.sendMessage("Mega printer busy.");return;}
        List<Voxel> plan;
        if(name.equals("again")) plan=ledger.getStringList(OWNER+".last").stream().map(Voxel::decode).toList();
        else if(names.contains(name) && !name.equals("custom")) plan=Models.make(name);
        else {p.sendMessage("/megaprint benchy | vase | gear | duck | panda | lighthouse | spool | again");return;}
        if(plan.isEmpty()) {p.sendMessage("Complete a design first.");return;}
        List<String> old=ledger.getStringList(OWNER+".mega");
        Map<Block,Material> previous=new HashMap<>();
        for(String encoded:old) {
            Voxel v=Voxel.decode(encoded);
            for(int i=0;i<27;i++) previous.put(megaBlock(v,i),v.material());
        }
        for(Voxel v:plan) for(int i=0;i<27;i++) {
            Block b=megaBlock(v,i);
            if(!b.isEmpty() && previous.get(b)!=b.getType()) {p.sendMessage("Mega bed obstructed at "+b.getX()+" "+b.getY()+" "+b.getZ());return;}
        }
        previous.forEach((b,m)->{if(b.getType()==m)b.setType(Material.AIR,false);});
        ledger.set(OWNER+".mega",plan.stream().map(Voxel::encode).toList());
        save();
        megaRunning=true;
        p.setAllowFlight(true);
        p.teleport(new Location(world,256.5,283,214.5,180,0));
        p.setFlying(true);
        new BukkitRunnable() {
            int n;
            public void run() {
                int end=Math.min(n+15,plan.size());
                while(n<end) {
                    Voxel v=plan.get(n++);
                    for(int i=0;i<27;i++) {
                        Block b=megaBlock(v,i);
                        if(b.isEmpty()) b.setType(v.material(),false);
                    }
                }
                if(n==plan.size()) {
                    megaRunning=false;
                    points.merge(OWNER,10,Integer::sum);
                    ledger.set(OWNER+".points",score(OWNER));
                    save();
                    if(p.isOnline()) p.sendMessage("Mega print complete • +10 points");
                    cancel();
                }
            }
        }.runTaskTimer(plugin,1,1);
    }
    private Block megaBlock(Voxel v,int i) {
        return world.getBlockAt(255+v.x()*3+i%3,265+v.y()*3+i/9,159+v.z()*3+(i/3)%3);
    }
    void ownerAction(Player p,String command,String[] args) {
        if(!started || !OwnerPanel.owner(p)) return;
        String model=args.length==0?"benchy":args[0].toLowerCase(Locale.ROOT);
        switch(command) {
            case "megaprint" -> mega(p,model);
            case "rainbowprint" -> {
                if(active.containsKey(OWNER) || !names.contains(model) || model.equals("custom")) {p.sendMessage("Choose an idle preset.");return;}
                begin(p,model,false);
                Job j=active.get(OWNER);
                if(j!=null) {
                    List<Voxel> rainbow=new ArrayList<>();
                    for(Voxel v:j.plan) rainbow.add(new Voxel(v.x(),v.y(),v.z(),wheelColors.get(Math.floorMod(v.y()+v.x()/3,8))));
                    j.plan=rainbow;
                    j.rainbow=true;
                    j.persist();
                }
            }
            case "printall" -> {
                int count=0;
                for(int i=0;i<8;i++) if(bayJob(i)==null) {
                    String type=names.get(i%4);
                    Job j=new Job(UUID.randomUUID(),i,type,Models.make(type),true);
                    j.clear();
                    active.put(j.id,j);
                    count++;
                }
                p.sendMessage("Started "+count+" showcase prints.");
            }
            case "repairprinter","cancelprint" -> {
                if(!model.matches("[1-8]")) {p.sendMessage("/"+command+" <1-8>");return;}
                controlBay(p,Integer.parseInt(model)-1,"reset");
            }
            case "givepoints" -> {
                Player target=args.length==2?Bukkit.getPlayerExact(args[0]):null;
                if(target==null || !args[1].matches("[1-9][0-9]{0,5}")) {p.sendMessage("/givepoints <player> <1-999999>");return;}
                UUID id=target.getUniqueId();
                int amount=Integer.parseInt(args[1]);
                long total=(long)score(id)+amount;
                if(total>1000000000) {p.sendMessage("Point limit reached.");return;}
                points.put(id,(int)total);
                ledger.set(id+".points",total);
                save();
                target.sendMessage("+"+amount+" print points");
                if(total-amount<INSTANT && total>=INSTANT)tycoon.unlocked(target);
                p.sendMessage("Awarded "+amount+" to "+target.getName());
            }
            case "raincoins" -> {
                if(args.length>0 && !model.matches("[1-9][0-9]{0,5}")) {p.sendMessage("/raincoins <1-999999>");return;}
                int amount=args.length==0?100:Integer.parseInt(model);
                int recipients=0;
                for(Player player:Bukkit.getOnlinePlayers()) {
                    if(economy.depositPlayer(player,amount).transactionSuccess()) {
                        recipients++;
                        player.sendMessage("§6Coin rain! +"+amount);
                    }
                }
                p.sendMessage("Paid "+recipients+" players.");
            }
            case "flex" -> Bukkit.broadcast(Component.text("Σ OWNER • "+p.getName()+" • ∞ coins • "+score(OWNER)+" points • "+ledger.getInt(OWNER+".completed")+" completed prints"));
        }
    }
}
