package mc.bambu;

import java.util.*;
import java.nio.file.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.milkbowl.vault.economy.Economy;
import static mc.bambu.Models.Voxel;

final class Tycoon implements Listener {
    static final String[] TIERS={"A1 Mini","A1","P1S","P2S Combo","X1 Carbon","H2C","H3C","Sigma Edition"};
    static final int[] COST={0,500,2500,10000,25000,100000,500000,1000000};
    static final String[] MATERIAL={"PLA","PETG","ABS","TPU","Carbon","Silk","Clear","Rainbow","Glow","Seasonal"};
    static final Material[] INPUT={Material.SUGAR_CANE,Material.GLASS,Material.COAL,Material.SLIME_BALL,
        Material.IRON_INGOT,Material.STRING,Material.AMETHYST_SHARD,Material.LAPIS_LAZULI,Material.GLOWSTONE_DUST,Material.EMERALD};
    static final String[] RANK={"Hobbyist","Maker","Engineer","Manufacturer","Industrialist","Print Legend"};
    static final String[] THEMES={"Functional","Vehicles","Miniatures","Multicolour","Inventions"};
    static final String[] EVENTS={"Filament Storm","Double Production","Mega Benchy","Factory Blackout","Golden Spool","Spaghetti Disaster","Mystery Shipment"};
    static final String[] FAULT={"AMS jam","Bed adhesion","Spaghetti","Calibration","Runout"};
    private final YamlConfiguration db=new YamlConfiguration();
    private final Path file;
    private final Economy money;
    private final District city;
    private final BambuMC plugin;
    private final PrintShop shop;
    private final Random random=new Random();
    private final Map<UUID,Long> taps=new HashMap<>();
    private final Set<UUID> loading=new HashSet<>();
    private final Map<UUID,Integer> marked=new HashMap<>();
    private final Set<UUID> participants=new HashSet<>();
    private int event=-1,remaining,boss,team,goal,clock;
    private long today;
    private boolean dirty;
    private final Set<String> changed=new HashSet<>();

    private final List<Voxel> giant=Models.make("benchy");
    private final Map<UUID,org.bukkit.entity.BlockDisplay> robots=new HashMap<>();
    private String mystery;
    private void robot(UUID id) {
        var bot=robots.remove(id);
        if(bot!=null)bot.remove();
    }
    void close(){
        gauge.removeAll();
        for(var bot:robots.values())bot.remove();
        robots.clear();
        save();
    }
    private void follow(Player player) {
        UUID id=player.getUniqueId();
        Location loc=player.getLocation().add(.85,1.35+.12*Math.sin(clock),.55);
        var bot=robots.get(id);
        if(bot==null || !bot.isValid()){
            bot=city.world.spawn(loc,org.bukkit.entity.BlockDisplay.class,b->{
                b.setPersistent(false);
                b.setBlock(Material.OBSERVER.createBlockData());
                var transform=b.getTransformation();
                transform.getScale().set(.38f);
                b.setTransformation(transform);
                b.setTeleportDuration(15);
            });
            robots.put(id,bot);
        }else bot.teleport(loc);
    }
    private void giantStep(int step){
        for(int i=giant.size()*(step-1)/goal;i<giant.size()*step/goal;i++){
            Voxel v=giant.get(i);
            int x=v.x()*2,y=227+v.y()*2,z=775+v.z()*2;
            city.box(x,y,z,x+1,y+1,z+1,v.material());
        }
    }
    private int blocksPending;
    private final Queue<Runnable> buildQueue=new ArrayDeque<>();

    Tycoon(BambuMC plugin,World world,PrintShop shop,Economy economy) {
        this.plugin=plugin;
        this.shop=shop;
        city=new District(plugin,world,shop);
        money=economy;
        file=plugin.getDataFolder().toPath().resolve("district.yml");
        try {
            if(Files.exists(file)) db.load(file.toFile());
            Path folder=file.resolveSibling("accounts");
            Files.createDirectories(folder);
            try(var files=Files.newDirectoryStream(folder,"*.yml")){
                for(Path path:files){
                    var account=new YamlConfiguration();
                    account.load(path.toFile());
                    for(String id:account.getKeys(false))db.set("players."+id,account.get(id));
                }
            }
        } catch(Exception ex){throw new IllegalStateException(ex);}
        Bukkit.getPluginManager().registerEvents(this,plugin);
    }
    private static long day(){return Math.floorDiv(System.currentTimeMillis(),86400000);}
    private static long week(){return (day()+3)/7;}
    private static String key(UUID id){return "players."+id+".";}
    private static String key(Player p){return key(p.getUniqueId());}
    private int n(String k){return db.getInt(k);}
    private void set(String k,Object v){
        db.set(k,v);
        if(k.startsWith("players."))changed.add(k.substring(8,k.indexOf('.',8)));
        else dirty=true;
    }
    private int add(String k,int amount){int value=Math.addExact(n(k),amount);set(k,value);return value;}
    private Set<String> keys(String k){var section=db.getConfigurationSection(k);return section==null?Set.of():section.getKeys(false);}
    void save(){
        for(String id:changed){
            var account=new YamlConfiguration();
            account.set(id,db.get("players."+id));
            Records.write(account,file.resolveSibling("accounts").resolve(UUID.fromString(id)+".yml"));
        }
        changed.clear();
        if(dirty){
            var shared=new YamlConfiguration();
            for(String k:db.getKeys(false))if(!k.equals("players"))shared.set(k,db.get(k));
            Records.write(shared,file);dirty=false;
        }
    }
    private void msg(Player p,String line){p.sendMessage("§aBambuMC §8› §f"+line);}
    private void link(Player p,String text,String command){
        p.sendMessage(Component.text("§b▸ "+text+" §7/"+command).clickEvent(ClickEvent.runCommand("/"+command)));
    }
    private boolean charge(Player p,int amount){
        if(amount==0)return true;
        if(amount>0 && money.has(p,amount) && money.withdrawPlayer(p,amount).transactionSuccess())return true;
        msg(p,"Requires "+amount+" coins.");return false;
    }
    private void collect(Player p){
        String k=key(p)+"credit";
        int amount=n(k);
        if(amount>0 && money.depositPlayer(p,amount).transactionSuccess()){
            set(k,0);msg(p,"+"+amount+" coins collected.");
        }
    }
    private void pay(UUID id,int amount){
        add(key(id)+"credit",amount);
        Player p=Bukkit.getPlayer(id);
        if(p!=null)collect(p);
    }
    private int number(String[] args,int index){
        if(index>=args.length || !args[index].matches("[0-9]{1,7}"))return -1;
        return Integer.parseInt(args[index]);
    }
    private int slot(UUID id){return n(key(id)+"plot")-1;}
    private int tier(UUID id){return n(key(id)+"tier");}
    private int prestige(UUID id){return n(key(id)+"prestige");}
    private String plot(int index){return "plots."+index+".";}
    private static final String[] TASKS={"Complete prints","Mine spools","Decode lab pads","Hit a red boss core","Craft filament batches","Finish daily parkour","Discover the secret archive"};
    private static final int[] TARGET={3,6,1,3,2,1,1};
    private static final String[] PATHS={"print","explore mine","explore lab","explore boss","filament","explore parkour","explore lab"};
    static List<Integer> tasks(UUID id,long date){
        Random rng=new Random(id.getMostSignificantBits()^id.getLeastSignificantBits()^(date*0x9E3779B97F4A7C15L));
        List<Integer> tasks=new ArrayList<>(List.of(1,2,3,5,6));
        Collections.shuffle(tasks,rng);
        return List.of(rng.nextBoolean()?0:4,tasks.get(0),tasks.get(1));
    }
    private void challenge(UUID id,int activity){
        String k=key(id)+"challenge.";
        long date=day();
        var tasks=tasks(id,date);
        if(activity>=0 && !tasks.contains(activity))return;
        if(db.getLong(k+"date")!=date){
            set(key(id)+"challenge",null);set(k+"date",date);
        }
        Player p=Bukkit.getPlayer(id);
        if(activity<0){
            if(p==null)return;
            msg(p,"Daily challenges • 250 coins each • all three earn 1,000 extra and 3 rainbow spools");
            for(int t:tasks)link(p,TASKS[t]+" "+n(k+t)+"/"+TARGET[t],PATHS[t]);
            return;
        }
        if(n(k+activity)>=TARGET[activity])return;
        int progress=add(k+activity,1);
        if(p!=null)msg(p,TASKS[activity]+" • "+progress+"/"+TARGET[activity]);
        if(progress!=TARGET[activity])return;
        pay(id,250);
        if(tasks.stream().allMatch(t->n(k+t)>=TARGET[t])){
            add(key(id)+"stock.7",3);pay(id,1000);
            milestones(id,"Challenge sets",add(key(id)+"sets",1));
            if(p!=null)msg(p,"Daily set completed • 1,000 bonus coins and three rainbow spools!");
        }
    }
    private final Map<UUID,Location> checkpoints=new HashMap<>();
    private void course(Player p,Location l){
        if(l.getBlockX()<28||l.getBlockX()>42||l.getBlockZ()<740||l.getBlockZ()>800)return;
        UUID id=p.getUniqueId();
        if(l.getY()<224.85){
            if(!tap(p,450))return;
            p.setFallDistance(0);
            p.teleportAsync(checkpoints.getOrDefault(id,new Location(city.world,35.5,225,742.5)));
            return;
        }
        if(!p.isOnGround()||p.isFlying())return;
        Material floor=l.clone().subtract(0,.1,0).getBlock().getType();
        if(floor==Material.EMERALD_BLOCK && (!checkpoints.containsKey(id)||l.getBlockY()>checkpoints.get(id).getBlockY())){
            checkpoints.put(id,new Location(city.world,l.getBlockX()+.5,l.getBlockY(),l.getBlockZ()+.5));
            msg(p,"Checkpoint saved • "+(l.getBlockZ()<770?"6":"12")+"/18");
            p.playSound(l,Sound.BLOCK_NOTE_BLOCK_CHIME,1,1.5f);
        }
        String k=key(id);
        if(floor==Material.GOLD_BLOCK && l.getBlockY()==234 && n(k+"jump")!=day()){
            set(k+"jump",day());pay(id,500);challenge(id,5);
            milestones(id,"Daily runs",add(k+"laps",1));msg(p,"Daily finish • +500 coins");
        }
    }
    private void account(Player p) {
        String k=key(p);
        set(k+"name",p.getName());
        if(!db.contains(k+"plot")){
            set(k+"plot",0);set(k+"stock.0",8);
            set(k+"skin",0);
        }
        collect(p);
    }
    void start() {
        today=day();
        if(n("arcadeVersion")!=3){
            city.arcade(today);set("arcadeVersion",3);set("courseDay",today);save();
        }
        if(n("courseDay")!=today){city.parkour(today);set("courseDay",today);}
        rollWeek();
        Bukkit.getScheduler().runTaskTimer(plugin,this::second,20,20);
        Bukkit.getScheduler().runTaskTimer(plugin,()->{
            if(blocksPending<2 && !buildQueue.isEmpty())buildQueue.remove().run();
            for(UUID id:participants) {
                Player p=Bukkit.getPlayer(id);
                if(p==null || p.getWorld()!=city.world)continue;
                Location l=p.getLocation();
                course(p,l);
                if(Math.abs(l.getX())<2 && l.getZ()>756 && l.getZ()<786 && l.getY()>=224 && l.getY()<225 && !p.isSneaking())
                    p.setVelocity(new org.bukkit.util.Vector(0,0,.45));
            }
        },5,5);
    }
    private static final Set<String> FACTORY_COMMANDS=Set.of("factory","prestige","maker","contract","fixprinter");
    @EventHandler public void suggestions(PlayerCommandSendEvent event){
        if(!access(event.getPlayer().getUniqueId()))
            event.getCommands().removeIf(name->FACTORY_COMMANDS.contains(name.startsWith("bambumc:")?name.substring(8):name));
    }
    boolean access(UUID id){
        return shop.score(id)>=PrintShop.INSTANT || slot(id)>=0 || prestige(id)>0 || db.getBoolean(key(id)+"legacy");
    }
    String remaining(UUID id){
        int left=Math.max(0,PrintShop.INSTANT-shop.score(id));
        int prints=(left+PrintShop.REWARD-1)/PrintShop.REWARD;
        return prints+(prints==1?" more print":" more prints")+" to unlock Instant and a factory";
    }
    void progress(Player p){
        link(p,remaining(p.getUniqueId()),"print");
    }
    void unlocked(Player p){
        Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline())p.updateCommands();});
        p.sendMessage("§6★ Instant printing unlocked! §fYour models now finish instantly.");
        if(slot(p.getUniqueId())<0)link(p,"Claim a free A1 Mini factory","factory");
        else link(p,"Return to your factory","factory");
        link(p,"Check supplies and recipes","filament");
        link(p,"See all unlocked commands","maker");
    }
    void welcome(Player p){
        account(p);
        UUID id=p.getUniqueId();
        if(slot(id)>=0 && shop.score(id)<PrintShop.INSTANT)set(key(id)+"legacy",true);
        if(!access(id)){
            link(p,"Choose a model • Benchy is free","print");
            link(p,"Explore the map","print visit");
            msg(p,shop.score(id)+"/100 points • +10 per print • "+remaining(id));
            return;
        }
        if(slot(id)<0){
            link(p,"Claim a free A1 Mini factory","factory");
            link(p,"Print or explore","print");
            link(p,"Factory commands","maker");
            return;
        }
        if(n(key(p)+"day")!=day()) link(p,"Claim your rotating bundle","daily");
        link(p,"Factory, contests and exploration","maker");
    }
    @EventHandler public void leave(PlayerQuitEvent e){
        UUID id=e.getPlayer().getUniqueId();
        checkpoints.remove(id);robot(id);titles.remove(id);participants.remove(id);marked.remove(id);taps.remove(id);
    }
    private void property(Player p,UUID id,boolean renovate){
        int index=slot(id);
        if(index<0 || n(key(id)+"sale")>0){msg(p,"Factory unavailable or listed for sale.");return;}
        if(shop.busyId(id) && (renovate || n(plot(index)+"ready")==0 || n(plot(index)+"edition")!=51)){msg(p,"Wait for this print to finish.");return;}
        if(!loading.add(id)){msg(p,"Preparing that plot.");return;}
        int level=tier(id),skin=n(key(id)+"skin");
        Runnable arrive=()->{
            loading.remove(id);
            if(!p.isOnline() || slot(id)!=index || shop.busyId(p.getUniqueId()))return;
            city.visit(p,District.x(index),225,District.z(index)+13);
            msg(p,"Plot "+(index+1)+" • "+TIERS[level]+" • /factory upgrade • /filament • /print");
            if(p.getUniqueId().equals(id)){
                link(p,"Choose a model","print");
                link(p,"Explore the mine","explore mine");
                link(p,"Check your printer and stock","factory status");
                link(p,"Manage production","maker");
                msg(p,"Front console • loom for supplies, crafter for prints, smithing table for factory stats.");
                if(level>=5)msg(p,"/factory expand adds a production line for 25,000 coins. /factory auto toggles production.");
            }
        };
        if(!renovate && n(plot(index)+"ready")==1 && n(plot(index)+"edition")==51){arrive.run();return;}
        msg(p,"Preparing factory "+(index+1)+"…");
        buildQueue.add(()->{
            blocksPending++;
            city.build(index,level,skin,level>=5?1+n(key(id)+"lines"):0,()->{
                blocksPending--;set(plot(index)+"edition",51);for(int t=0;t<10;t++)if(db.getBoolean(key(id)+"mini."+t))city.mini(index,t);set(plot(index)+"ready",1);save();arrive.run();
            },()->{blocksPending--;loading.remove(id);});
        });
    }
    private void assign(Player p) {
        UUID id=p.getUniqueId();
        if(slot(id)>=0)return;
        int index=n("next");
        if(index>=512){msg(p,"District full.");return;}
        set("next",index+1);set(key(id)+"plot",index+1);
        set(plot(index)+"owner",id.toString());
        save();
    }
    int bay(UUID id){
        int index=slot(id);
        return index>=0 && n(plot(index)+"ready")==1 && !loading.contains(id) && n(key(id)+"sale")==0?8+index:-1;
    }
    int boost(UUID id){return tier(id)+prestige(id)+n(key(id)+"nozzle");}
    String title(UUID id){return RANK[Math.min(5,tier(id)*5/7+prestige(id))];}
    private void factory(Player p,String action,String[] args) {
        UUID id=p.getUniqueId();String k=key(id);
        if(action.equals("visit")){
            Player target=args.length>1?Bukkit.getPlayerExact(args[1]):null;
            if(target==null)msg(p,"/factory visit <online player>");else property(p,target.getUniqueId(),false);
            return;
        }
        if(action.equals("buy")){
            int index=number(args,1)-1;
            String owner=db.getString(plot(index)+"owner");
            if(owner==null || tier(id)>0 || n(k+"sale")>0){msg(p,"Sell any upgraded factory first, then /factory buy <plot ID>.");return;}
            int starter=slot(id);
            UUID seller=UUID.fromString(owner);
            int price=n(key(seller)+"sale");
            if(price<=0 || seller.equals(id) || slot(seller)!=index || loading.contains(seller) || shop.busyId(seller)){msg(p,"Listing unavailable.");return;}
            if(starter>=0 && (args.length<3 || !args[2].equals("confirm"))){
                msg(p,"Trade your starter plot and its equipment plus "+price+" coins for plot "+(index+1)+". /factory buy "+(index+1)+" confirm");return;
            }
            if(!charge(p,price))return;
            for(String field:List.of("plot","tier","skin","nozzle","pet","lines")){
                int old=n(k+field);
                set(k+field,n(key(seller)+field));set(key(seller)+field,starter>=0?old:0);
            }
            if(starter>=0){
                set(plot(starter)+"owner",seller.toString());
                set(plot(starter)+"ready",0);
                set(key(seller)+"plot",starter+1);
            }
            set(plot(index)+"owner",id.toString());set(key(seller)+"sale",0);
            robot(id);
            set(key(seller)+"auto",0);set(k+"auto",0);
            set(plot(index)+"ready",0);robot(seller);
            pay(seller,price);save();msg(p,"Factory purchased.");property(p,id,false);return;
        }
        if(action.equals("unlist")){set(k+"sale",0);save();return;}
        if(n(k+"sale")>0){msg(p,"Listed for "+n(k+"sale")+" coins. /factory unlist");return;}
        if(slot(id)<0 && !action.isEmpty()){msg(p,"Use /factory to claim a free workshop or /market to buy one.");return;}
        assign(p);
        if(slot(id)<0||loading.contains(id))return;
        int level=tier(id);
        if(action.equals("sell")){
            int price=number(args,1);
            if(price<1 || level<1 || shop.busyId(id)){msg(p,"Finish printing and upgrade once, then /factory sell <coins>.");return;}
            set(k+"sale",price);msg(p,"Sale includes the printer, installed lines, nozzle, trim and robot.");msg(p,"Listed plot "+(slot(id)+1)+" for "+price+". /factory unlist to cancel.");return;
        }
        if(action.equals("upgrade")){
            if(level==7){msg(p,"Top tier reached. /prestige");return;}
            if(!charge(p,COST[level+1]))return;
            add(k+"tier",1);
            msg(p,"Unlocked "+TIERS[level+1]);badge(id,"Printer "+TIERS[level+1]);
        }
        if(action.equals("paint"))set(k+"skin",(n(k+"skin")+1)%Math.max(1,n(k+"skins")+1));
        if(action.equals("status")){
            msg(p,TIERS[level]+" • Prestige "+prestige(id)+" • "+n(k+"runs")+"/25 prints • nozzle "+n(k+"nozzle")+"/5");
            int t=n(k+"selected");
            msg(p,MATERIAL[t]+" × "+n(k+"stock."+t)+" • "+(level>=5?1+n(k+"lines"):0)+" lines • "+(n(k+"auto")==1?"running":"paused"));
            if(db.contains(k+"fault"))link(p,"Repair "+db.getString(k+"fault"),"fixprinter "+db.getString(k+"code"));
            return;
        }
        if(action.equals("expand")){
            if(level<5||n(k+"lines")>=2){msg(p,"H2C or higher required. Maximum three lines.");return;}
            if(!charge(p,25000))return;
            add(k+"lines",1);msg(p,"Installed line "+(1+n(k+"lines"))+".");
        }
        if(action.equals("auto")){
            if(level<5){msg(p,"Upgrade to H2C for automatic production.");return;}
            set(k+"auto",1-n(k+"auto"));
            msg(p,n(k+"auto")==1?"Automation on • one selected spool per line per minute online":"Automation off");return;
        }
        if(action.equals("pet")){
            if(n(k+"pet")==0 && !charge(p,300))return;
            set(k+"pet",n(k+"pet")==1?2:1);robot(id);
        }
        if(action.equals("nozzle")){
            int lv=n(k+"nozzle");
            if(lv>=5 || !charge(p,250*(lv+1)))return;
            add(k+"nozzle",1);msg(p,"Nozzle level "+(lv+1));return;
        }
        if(action.equals("prestige")){
            if(level<7 || n(k+"runs")<25){msg(p,"Reach Sigma Edition and finish 25 prints this cycle.");return;}
            if(args.length<2 || !args[1].equals("confirm")){msg(p,"/prestige confirm resets the printer and nozzle for a permanent speed and income bonus.");return;}
            set(k+"auto",0);add(k+"prestige",1);set(k+"tier",0);set(k+"runs",0);set(k+"nozzle",0);
            add(k+"skins",1);badge(id,"Prestige "+prestige(id));
            msg(p,"Prestige "+prestige(id)+(prestige(id)==3?" • Customer contracts unlocked!":""));
        }
        level=tier(id);
        if(level<7)msg(p,"Next • "+TIERS[level+1]+" for "+COST[level+1]+" coins");
        boolean rebuild=action.equals("expand")||action.equals("upgrade")||action.equals("prestige")||action.equals("paint");
        if(rebuild)set(plot(slot(id))+"ready",0);
        save();property(p,id,rebuild);
    }

    private void daily(Player p){
        String k=key(p);
        long now=day();
        if(n(k+"day")==now){msg(p,"Already claimed. New bundle at midnight UTC.");return;}
        int streak=n(k+"day")==now-1?n(k+"streak")+1:1;
        int type;
        do {type=random.nextInt(10);} while(type==db.getInt(k+"previous",-1));
        int qty=2+random.nextInt(6);
        int coins=75+random.nextInt(151)+25*((streak-1)%7);
        set(k+"day",now);set(k+"previous",type);set(k+"streak",streak);
        add(k+"stock."+type,qty);add(k+"stock."+random.nextInt(5),2);
        int bonus;
        do {bonus=random.nextInt(3);}while(bonus==db.getInt(k+"lastBonus",-1));
        set(k+"lastBonus",bonus);
        if(bonus==0 || streak%7==0) add(k+"skins",1);
        if(bonus==1)add(k+"scrap",4);
        if(bonus==2)add(k+"stock.8",2);
        pay(p.getUniqueId(),coins);milestones(p.getUniqueId(),"Daily claims",add(k+"days",1));
        msg(p,"Day "+streak+" • "+coins+" coins • "+qty+" "+MATERIAL[type]+" + two surprise spools • "+List.of("paint","scrap","glow").get(bonus));
    }
    private void badge(UUID id,String title) {
        String k=key(id)+"medals."+title;
        if(db.contains(k))return;
        set(k,true);
        Player p=Bukkit.getPlayer(id);
        if(p!=null)msg(p,"Achievement • "+title);
    }
    private void milestones(UUID id,String title,int value) {
        for(int goal:new int[]{1,3,5,10,20,35,50,75,100,150,200,300,500,750,1000})
            if(value>=goal)badge(id,title+" "+goal);
    }
    private int type(String value) {
        for(int i=0;i<MATERIAL.length;i++) if(MATERIAL[i].equalsIgnoreCase(value))return i;
        return -1;
    }
    private void filament(Player p,String[] args){
        String k=key(p);
        if(args.length==0){
            msg(p,"/filament craft <type> uses 3 ingredients • select with /filament use <type>");
            for(int i=0;i<10;i++)msg(p,MATERIAL[i]+" ×"+n(k+"stock."+i)+" • "+INPUT[i]);
            msg(p,"/filament buy <type> [1–64] • /filament sell <type> <price> • /filament recycle");return;
        }
        if(args[0].equals("recycle")){
            if(n(k+"scrap")<2){msg(p,"Requires two scraps.");return;}
            add(k+"scrap",-2);add(k+"stock.0",1);msg(p,"Recycled one PLA spool.");return;
        }
        int t=args.length>1?type(args[1]):-1;
        if(t<0){msg(p,"See /filament for types.");return;}
        String stock=k+"stock."+t;
        switch(args[0]){
            case "use" -> {set(k+"selected",t);msg(p,"Selected "+MATERIAL[t]);}
            case "craft" -> {
                if(t==9 && day()%7!=0){msg(p,"Seasonal crafting opens on Thursdays UTC.");return;}
                if(!p.getInventory().containsAtLeast(new ItemStack(INPUT[t]),3)){msg(p,"Bring three "+INPUT[t]);return;}
                p.getInventory().removeItem(new ItemStack(INPUT[t],3));add(stock,4);
                challenge(p.getUniqueId(),4);milestones(p.getUniqueId(),"Crafted",add(k+"crafts",1));msg(p,"Made four "+MATERIAL[t]+" spools.");
            }
            case "buy" -> {
                int amount=args.length>2?number(args,2):1;
                if(amount<1 || amount>64){msg(p,"Choose 1–64 spools.");return;}
                if(charge(p,(25+20*t)*amount)){add(stock,amount);msg(p,"Bought "+amount+" "+MATERIAL[t]);}
            }
            case "sell" -> {
                int price=number(args,2);
                if(price<1||n(stock)<1){msg(p,"Need a spool and a positive price.");return;}
                if(list(p,"spool",price,t))add(stock,-1);
            }
        }
    }
    private void repair(Player p,String action){
        String k=key(p);
        String code=db.getString(k+"code","");
        if(code.isEmpty()){msg(p,"Printer calibrated.");return;}
        if(!action.equals(code)){msg(p,"Match the calibration code • /fixprinter "+code);return;}
        set(k+"fault",null);set(k+"code",null);add(k+"scrap",2);
        milestones(p.getUniqueId(),"Repairs",add(k+"repairs",1));msg(p,"Recovered two scraps. /filament recycle");
    }
    private void fault(UUID id,int mode) {
        String k=key(id);
        set(k+"fault",FAULT[mode]);set(k+"code",Integer.toString(100+random.nextInt(900)));
        set(k+"recover",System.currentTimeMillis()+120000);
    }
    boolean ready(Player p) {
        if(loading.contains(p.getUniqueId())){msg(p,"Wait for your factory to open.");return false;}
        if(slot(p.getUniqueId())<0)return true;
        if(slot(p.getUniqueId())>=0 && n(plot(slot(p.getUniqueId()))+"ready")==0){
            property(p,p.getUniqueId(),false);
            msg(p,"Use /print once your factory opens.");return false;
        }
        if(OwnerPanel.owner(p))return true;
        String k=key(p);
        if(n(k+"sale")>0){msg(p,"/factory unlist to resume printing.");return false;}
        if(db.contains(k+"fault")){
            if(System.currentTimeMillis()>=db.getLong(k+"recover")) {set(k+"fault",null);set(k+"code",null);}
            else {msg(p,db.getString(k+"fault")+" • /fixprinter "+db.getString(k+"code")+" or wait two minutes.");return false;}
        }
        return true;
    }
    void finished(UUID id,String model,int previous) {
        String k=key(id);
        if(slot(id)<0 && previous<PrintShop.INSTANT && !db.getBoolean(k+"legacy") && prestige(id)==0){
            // Shared training jobs never consume spools, jam, or count toward a factory cycle.
            pay(id,5);
            save();
            return;
        }
        challenge(id,0);int runs=add(k+"runs",1);
        milestones(id,"Prints",add(k+"printed",1));
        milestones(id,"Model "+model,add(k+"model."+model,1));
        int chosen=n(k+"selected");
        int t=n(k+"stock."+chosen)>0?chosen:0;
        boolean loaded=n(k+"stock."+t)>0;
        int profit=0;
        if(loaded){
            add(k+"stock."+t,-1);
            profit=(int)Math.min(100000, (100+40*t)*(1+tier(id)*tier(id))*(1+.15*prestige(id))*(event==1?2:1));
            pay(id,profit);
            badge(id,"Printed "+MATERIAL[t]);
            if(n(k+"stock."+t)==0 && !id.equals(PrintShop.OWNER))fault(id,4);
            if(!db.contains(k+"mini."+t)){
                set(k+"mini."+t,true);
                badge(id,"Miniature "+MATERIAL[t]);
                if(slot(id)>=0)city.mini(slot(id),t);
            }
        }
        if(runs%13==0 && !id.equals(PrintShop.OWNER) && !db.contains(k+"fault"))fault(id,random.nextInt(4));
        if(event==2 || event==6 && model.equals(mystery)){
            marked.put(id,1);
            team++;
            if(event==2)giantStep(team);
            if(team>=goal)endEvent(true);
        }
        Player p=Bukkit.getPlayer(id);
        if(p!=null){
            msg(p,loaded?"Production +"+profit+" coins • "+MATERIAL[t]:"Free practice • craft filament for production income.");
            if(db.contains(k+"fault"))msg(p,db.getString(k+"fault")+" • /fixprinter "+db.getString(k+"code"));
        }
        if(prestige(id)>=3 && db.getLong(k+"deadline")>System.currentTimeMillis() && model.equals(db.getString(k+"request")) && add(k+"remaining",-1)==0){
            set(k+"deadline",0);pay(id,20000);milestones(id,"Contracts",add(k+"orders",1));
            if(p!=null)msg(p,"Order delivered • 20,000 coins.");
        }
        save();
    }
    private void contract(Player p) {
        UUID id=p.getUniqueId();String k=key(id);
        if(prestige(id)<3){msg(p,"Customer contracts unlock at prestige 3.");return;}
        long now=System.currentTimeMillis();
        if(db.getLong(k+"deadline")<=now) {
            set(k+"client",List.of("Daniel","Maya","Priya","Kai","Ari").get(random.nextInt(5)));
            set(k+"request",List.of("benchy","duck","gear","vase","panda","spool","lighthouse").get(random.nextInt(7)));
            set(k+"remaining",2+random.nextInt(4));set(k+"deadline",now+900000);
        }
        msg(p,db.getString(k+"client")+" needs "+n(k+"remaining")+" × "+db.getString(k+"request")+" in "+(db.getLong(k+"deadline")-now)/1000+"s • 20,000 coins");
    }
    private final Path designsPath(){return file.resolveSibling("designs");}
    private int snapshot(Player p) {
        List<String> blocks=shop.last(p.getUniqueId());
        if(blocks.isEmpty()){msg(p,"Complete a print first.");return 0;}
        int id=add("designCount",1);
        try {
            Files.createDirectories(designsPath());
            Files.write(designsPath().resolve(id+".txt"),blocks);
        }catch(Exception e){throw new IllegalStateException(e);}
        return id;
    }
    private List<String> design(int id){
        try{return Files.readAllLines(designsPath().resolve(id+".txt"));}
        catch(Exception ex){throw new IllegalStateException("Missing design "+id,ex);}
    }
    private boolean list(Player p,String kind,int price,int material) {
        if(price<1){msg(p,"Specify a positive coin price.");return false;}
        long count=keys("market").stream().filter(i->p.getUniqueId().toString().equals(db.getString("market."+i+".owner"))).count();
        if(count>=5){msg(p,"Five listings per player. /market remove <ID>");return false;}
        int design=kind.equals("spool")?0:snapshot(p);
        if(design==0 && !kind.equals("spool"))return false;
        int id=add("listing",1);
        String k="market."+id+".";
        set(k+"owner",p.getUniqueId().toString());set(k+"price",price);set(k+"kind",kind);
        set(k+"model",shop.latest(p.getUniqueId()));set(k+"material",material);set(k+"design",design);
        if(kind.equals("auction"))set(k+"ends",System.currentTimeMillis()+3600000);
        msg(p,"Listed #"+id+" • "+price+" coins");return true;
    }
    private void market(Player p,String[] a,boolean trending) {
        UUID id=p.getUniqueId();
        int index=number(a,1);
        String k="market."+index+".";
        if(a.length==0 || a[0].equals("page")){
            List<String> lines=new ArrayList<>();
            for(String seller:keys("players")){
                String s="players."+seller+".";
                if(access(id) && n(s+"sale")>0)lines.add("Factory "+n(s+"plot")+" • "+TIERS[n(s+"tier")]+" • "+n(s+"sale")+"c • /factory buy "+n(s+"plot"));
            }
            List<String> entries=new ArrayList<>(keys("market"));
            if(trending)entries.sort(Comparator.comparingInt(s->-n("market."+s+".sales")));
            for(String item:entries){
                String row="market."+item+".";
                String kind=db.getString(row+"kind");
                String label=kind.equals("spool")?MATERIAL[n(row+"material")]:kind+" "+db.getString(row+"model","print");
                lines.add("#"+item+" "+label+" • "+db.getString("players."+db.getString(row+"owner")+".name")+" • "+n(row+"price")+"c • "+n(row+"sales")+" sales");
            }
            int page=Math.max(index,1);
            msg(p,"Market "+page+" • /market buy ID • /market bid ID price • /market page 2");
            lines.stream().skip((page-1)*8L).limit(8).forEach(line->msg(p,line));
            if(lines.isEmpty())msg(p,"Open the first listing with /publish 100.");return;
        }
        if(a[0].equals("claim")){
            int code=number(a,1);
            if(!db.getBoolean(key(id)+"owned."+code)){msg(p,"See /market library");return;}
            msg(p,shop.receive(id,design(code))?"Loaded • /print gift":"Empty your gift slot first.");return;
        }
        if(a[0].equals("library")){msg(p,"/market claim <ID> • "+keys(key(id)+"owned"));return;}
        if(!db.contains(k+"owner")){msg(p,"Unknown listing.");return;}
        UUID seller=UUID.fromString(db.getString(k+"owner"));
        String kind=db.getString(k+"kind");
        int price=n(k+"price"),model=n(k+"design");
        if(a[0].equals("remove") && seller.equals(id) && !db.contains(k+"bidder")){
            if(kind.equals("spool"))add(key(id)+"stock."+n(k+"material"),1);
            set("market."+index,null);msg(p,"Listing removed.");return;
        }
        if(seller.equals(id)){msg(p,"You own this listing.");return;}
        if(kind.equals("auction")){
            int offer=number(a,2);
            if(!a[0].equals("bid") || offer<=price || db.getLong(k+"ends")<=System.currentTimeMillis()){
                msg(p,"Bid above "+price+" with /market bid "+index+" <coins>");return;
            }
            if(!charge(p,offer))return;
            if(db.contains(k+"bidder"))pay(UUID.fromString(db.getString(k+"bidder")),price);
            set(k+"bidder",id.toString());set(k+"price",offer);msg(p,"High bid • "+offer);return;
        }
        if(!a[0].equals("buy"))return;
        if(model>0 && db.getBoolean(key(id)+"owned."+model)){msg(p,"Already in your library.");return;}
        if(!charge(p,price))return;
        if(model==0){
            add(key(id)+"stock."+n(k+"material"),1);set("market."+index,null);msg(p,"Spool received.");
        }else{
            set(key(id)+"owned."+model,true);add(k+"sales",1);
            link(p,"Load design "+model,"market claim "+model);
        }
        pay(seller,price);
        milestones(seller,"Sales",add(key(seller)+"sales",1));
    }
    private void auctions(){
        for(String i:new ArrayList<>(keys("market"))){
            String k="market."+i+".";
            if(!db.contains(k+"ends") || db.getLong(k+"ends")>System.currentTimeMillis())continue;
            if(db.contains(k+"bidder")){
                set("players."+db.getString(k+"bidder")+".owned."+n(k+"design"),true);
                pay(UUID.fromString(db.getString(k+"owner")),n(k+"price"));
            }
            set("market."+i,null);
        }
    }
    private void display(int design,int x,int y,int z) {
        city.box(x-8,y,z-8,x+8,y+14,z+8,Material.AIR);
        if(design>0)for(String line:design(design)){
            Voxel v=Voxel.decode(line);
            city.put(x+v.x(),y+v.y(),z+v.z(),v.material());
        }
    }
    private void rollWeek() {
        if(db.getLong("week")==week())return;
        String winner=keys("entries").stream().max(Comparator.comparingInt(i->n("entries."+i+".votes"))).orElse(null);
        if(winner!=null){
            String k="entries."+winner+".";
            UUID id=UUID.fromString(db.getString(k+"maker"));
            int model=n(k+"design");
            city.box(-38,232,-14,-22,232,2,Material.SEA_LANTERN);
            display(model,-30,233,-6);
            pay(id,50000);badge(id,"Weekly winner");
            Bukkit.broadcast(Component.text("Print of the week • "+db.getString(key(id)+"name")));
        }
        set("entries",null);set("week",week());save();
    }
    private void contest(Player p,String[] args){
        rollWeek();
        String action=args.length==0?"":args[0];
        int index=number(args,1);
        String k="entries."+index+".";
        if(action.equals("enter")){
            if(!shop.latest(p.getUniqueId()).equals("custom")){msg(p,"Submit your own /print custom design before entering.");return;}
            if(db.getLong(key(p)+"entry")==week()){msg(p,"One entry each week.");return;}
            int model=snapshot(p);
            if(model==0)return;
            index=keys("entries").size()+1;
            k="entries."+index+".";
            set(k+"maker",p.getUniqueId().toString());set(k+"design",model);set(key(p)+"entry",week());
            msg(p,"Entry #"+index);return;
        }
        if(action.equals("view") && db.contains(k+"maker")){
            if(!tap(p,5000))return;
            display(n(k+"design"),0,224,815);city.visit(p,0,224,803);msg(p,"/contest vote "+index);return;
        }
        if(action.equals("vote") && db.contains(k+"maker")){
            if(p.getUniqueId().toString().equals(db.getString(k+"maker")) || db.getLong(key(p)+"vote")==week()){
                msg(p,"Vote once per week for another maker.");return;
            }
            add(k+"votes",1);set(key(p)+"vote",week());msg(p,"Vote recorded.");return;
        }
        msg(p,"Weekly theme • "+THEMES[(int)(week()%5)]+" • /contest enter • /contest view ID • "+keys("entries").size()+" entries");
        keys("entries").stream().skip(Math.max(0,index-1)*8L).limit(8).forEach(i->link(p,"#"+i+" • "+n("entries."+i+".votes")+" votes","contest view "+i));
    }
    private boolean tap(Player p,long delay){
        long now=System.currentTimeMillis();
        if(now<taps.getOrDefault(p.getUniqueId(),0L))return false;
        taps.put(p.getUniqueId(),now+delay);return true;
    }
    private void travel(Player p,String place){
        if(!tap(p,1000))return;
        participants.add(p.getUniqueId());
        switch(place){
            case "mine" -> {city.visit(p,0,211,801);msg(p,"Tap crystals and copper to recover spools.");}
            case "parkour" -> {checkpoints.remove(p.getUniqueId());city.visit(p,35,225,742);msg(p,"Head south to gold. Emerald saves your progress. /explore parkour resets.");}
            case "boss" -> {city.visit(p,0,224,754);msg(p,"Tap the red core when it flashes. Match the lit pads to recharge.");}
            default -> {city.visit(p,0,224,739);msg(p,"Abandoned lab • tap four colour pads in order. Face south. Start with pad "+(1+(day()+n(key(p)+"puzzle")*3)%4)+" counting from the west. Secret passage to the northwest.");}
        }
    }
    private void startEvent(){
        int last=n("lastEvent");
        do {event=random.nextInt(EVENTS.length);} while(event==last);
        set("lastEvent",event);
        team=0;goal=Math.max(3,Bukkit.getOnlinePlayers().size());remaining=600;
        marked.clear();
        Bukkit.broadcast(Component.text(EVENTS[event]+" has started • /event"));
        if(event==2)city.box(-16,227,767,17,256,784,Material.AIR);
        if(event==6)mystery=List.of("duck","gear","benchy","vase").get(random.nextInt(4));
        if(event==4)city.put(-12,224,742+random.nextInt(12),Material.GOLD_BLOCK);
        if(event==5)for(int i=0;i<goal;i++)city.put(-17+i%16,224,761+i/16,Material.ORANGE_WOOL);
    }
    private void endEvent(boolean won){
        if(won) for(UUID id:marked.keySet())pay(id,1000);
        if(event==5)city.box(-17,224,761,-2,224,770,Material.AIR);
        if(event==4)for(int z=742;z<754;z++)if(city.world.getBlockAt(-12,224,z).getType()==Material.GOLD_BLOCK)city.put(-12,224,z,Material.AIR);
        Bukkit.broadcast(Component.text(EVENTS[event]+(won?" completed!":" finished.")));
        event=-1;marked.clear();
    }
    private int nextEvent=1800;
    private final Set<UUID> fighters=new HashSet<>();
    private int maxBoss,lastHit;
    private final org.bukkit.boss.BossBar gauge=Bukkit.createBossBar("Extruder",org.bukkit.boss.BarColor.RED,org.bukkit.boss.BarStyle.SEGMENTED_10);
    private void bossTick(){
        if(boss>0 && clock-lastHit>90){fighters.clear();boss=0;}
        if(boss<=0){gauge.removeAll();return;}
        boolean hot=clock%6<3;
        gauge.setColor(hot?org.bukkit.boss.BarColor.RED:org.bukkit.boss.BarColor.BLUE);
        gauge.setTitle("Extruder • "+boss+"/"+maxBoss+" • "+(hot?"Tap the red core":"Cooling • charge at the pads"));
        gauge.setProgress((double)boss/maxBoss);
        for(Player p:Bukkit.getOnlinePlayers()){
            Location l=p.getLocation();
            if(l.getWorld()==city.world && Math.abs(l.getX())<18 && Math.abs(l.getZ()-758)<18 && l.getY()>=223)gauge.addPlayer(p);
            else gauge.removePlayer(p);
        }
    }
    final Map<UUID,String> titles=new java.util.concurrent.ConcurrentHashMap<>();
    private void second(){
        clock++;bossTick();
        if(clock%5==0)save();
        if(clock%60==0){
            auctions();rollWeek();
            if(today!=day()){checkpoints.clear();today=day();city.parkour(today);set("courseDay",today);}
        }
        if(Bukkit.getOnlinePlayers().isEmpty())return;
        if(event<0 && --nextEvent<=0){startEvent();nextEvent=1800+random.nextInt(1201);}
        else if(event>=0 && --remaining<=0)endEvent(false);
        if(clock%3==0 && city.world.isChunkLoaded(0,758>>4)){
            Block core=city.world.getBlockAt(0,225,758);
            if(core.getChunk().isLoaded())core.setType(clock%6==0?Material.REDSTONE_BLOCK:Material.IRON_BLOCK,false);
        }
        for(Player p:city.world.getPlayers()){
            Location l=p.getLocation();
            int x=l.getBlockX(),z=l.getBlockZ();
            String k=key(p);
            if(prestige(p.getUniqueId())>0) titles.put(p.getUniqueId(),title(p.getUniqueId()));
            if(Math.floorMod(clock+p.getUniqueId().hashCode(),60)==0 && slot(p.getUniqueId())>=0 && !loading.contains(p.getUniqueId()) && n(k+"auto")==1 && n(k+"tier")>=5 && n(k+"sale")==0 && !db.contains(k+"fault")){
                int t=n(k+"selected");
                int count=Math.min(n(k+"stock."+t),1+n(k+"lines"));
                if(count>0){
                    add(k+"stock."+t,-count);
                    for(int i=0;i<count;i++)city.production(slot(p.getUniqueId()),i,t);
                    int revenue=count*(100+40*t)*n(k+"tier")*(event==1?2:1);
                    pay(p.getUniqueId(),revenue);
                    milestones(p.getUniqueId(),"Automatic batches",add(k+"batches",count));
                    msg(p,"Factory batch • +"+revenue+" coins • "+MATERIAL[t]);
                }
            }
            if(slot(p.getUniqueId())>=0 && db.contains(k+"fault") && System.currentTimeMillis()>=db.getLong(k+"recover")){
                set(k+"fault",null);set(k+"code",null);msg(p,"Printer ready.");
            }
            if(n(k+"pet")==1){
                follow(p);
                p.spawnParticle(Particle.END_ROD,l.clone().add(1,1,0),4,.15,.15,.15,.01);
                if(db.contains(k+"fault"))set(k+"recover",Math.min(db.getLong(k+"recover"),System.currentTimeMillis()+15000));
            }
            if(!participants.contains(p.getUniqueId()))continue;
            if(Math.abs(x)>72 || z<700 || z>860){participants.remove(p.getUniqueId());continue;}
            if(event==0 && clock%4==0 && Math.abs(x)<16 && z<760){
                p.spawnParticle(Particle.FALLING_SPORE_BLOSSOM,l.clone().add(0,3,0),15,2,1,2);
                add(k+"stock."+random.nextInt(10),1);msg(p,"Caught a storm spool!");
            }
        }
    }
    @EventHandler public void touch(PlayerInteractEvent e) {
        Player p=e.getPlayer();Block b=e.getClickedBlock();
        if(b==null || b.getWorld()!=city.world || e.getHand()!=EquipmentSlot.HAND || e.getAction()!=Action.RIGHT_CLICK_BLOCK || shop.busyId(p.getUniqueId()))return;
        int x=b.getX(),z=b.getZ(),y=b.getY();
        int plot=slot(p.getUniqueId());
        if(plot>=0 && z==District.z(plot)+12 && y==226 && !loading.contains(p.getUniqueId())){
            int dx=x-District.x(plot);
            if(dx==-8||dx==-6||dx==-4){
                e.setCancelled(true);
                Bukkit.getScheduler().runTask(plugin,()->{
                    if(!p.isOnline()||shop.busyId(p.getUniqueId()))return;
                    if(dx==-6)shop.command(p,"print",new String[0]);
                    else command(p,dx==-8?"filament":"factory",dx==-8?new String[0]:new String[]{"status"});
                });
            }
            return;
        }
        if(Math.abs(x)>25 || z<727 || z>824 || y<210)return;
        e.setCancelled(true);
        String k=key(p);UUID id=p.getUniqueId();
        if(z>=802 && y==211 && (b.getType()==Material.COPPER_ORE || b.getType()==Material.AMETHYST_BLOCK) && tap(p,750)){
            Material before=b.getType();b.setType(Material.DEEPSLATE,false);
            Bukkit.getScheduler().runTaskLater(plugin,()->{if(b.getType()==Material.DEEPSLATE)b.setType(before,false);},300);
            int t=random.nextInt(10);add(k+"stock."+t,1);msg(p,"+1 "+MATERIAL[t]);
            challenge(id,1);milestones(id,"Mined",add(k+"mined",1));
        } else if(x==5 && z==731 && y==224 && n(k+"secret")!=day()){
            challenge(id,6);set(k+"secret",day());add(k+"stock.8",4);badge(id,"Secret archive");msg(p,"Secret room • +4 glow");
        } else if(z>=750 && z<=751 && y==224 && x>=4 && x<=14 && (x-4)%3<2 && tap(p,250)){
            int progress=n(k+"puzzle");
            int expected=(int)((day()+progress*3)%4);
            int next=(x-4)/3==expected?progress+1:0;
            if(next==4){
                challenge(id,2);next=0;add(k+"charge",1);badge(id,"Decoded");
                if(event==3){marked.put(id,1);endEvent(true);}
                msg(p,"Decoded • charged for the boss.");
            }
            set(k+"puzzle",next);msg(p,"Next pad from west • "+(1+(day()+next*3)%4));
        } else if(x==0 && z==758 && y==225 && tap(p,500)){
            if(b.getType()!=Material.REDSTONE_BLOCK){msg(p,"Wait for red.");return;}
            if(boss<=0){
                int near=0;
                for(Player nearby:city.world.getPlayers())if(nearby.getLocation().distanceSquared(b.getLocation())<324)near++;
                maxBoss=boss=Math.max(10,near*4);
            }
            lastHit=clock;
            int hit=n(k+"charge")>0?5:1;
            if(hit==5)add(k+"charge",-1);
            challenge(id,3);fighters.add(id);boss-=hit;msg(p,"Extruder core • "+Math.max(0,boss)+" HP");
            if(boss<=0){
                for(UUID fighter:fighters){pay(fighter,300);milestones(fighter,"Boss wins",add(key(fighter)+"kills",1));}
                gauge.removeAll();fighters.clear();city.world.spawnParticle(Particle.FIREWORK,b.getLocation(),80,2,2,2,.1);
            }
        } else if((event==4 && x==-12 && b.getType()==Material.GOLD_BLOCK) || (event==5 && b.getType()==Material.ORANGE_WOOL && z>=761 && z<=770)){
            b.setType(Material.AIR,false);marked.put(id,1);if(event==4 || ++team>=goal)endEvent(true);
        }
    }
    private void help(Player p){
        link(p,"Start or visit your workshop","factory");
        link(p,"Random daily supplies","daily");
        link(p,"Today’s three challenges","challenges");
        link(p,"Recipes and stock","filament");
        link(p,"Print and earn","print");
        link(p,"Factories and designs","market");
        link(p,"Weekly vote","contest");
        link(p,"Community event","event");
        link(p,"Abandoned lab","explore lab");
        link(p,"Filament mine","explore mine");
        link(p,"Daily parkour","explore parkour");
        link(p,"Extruder boss","explore boss");
        link(p,"View printer and stock","factory status");
        msg(p,"/factory status • /factory expand • /factory visit <player> • /publish <coins> • /auction <coins> • /trending");
        msg(p,"/factory upgrade • /factory sell <price> • /factory nozzle • /factory pet • /factory auto • /factory paint • /achievements • /prestige • /contract");
    }
    void command(Player p,String cmd,String[] args){
        UUID id=p.getUniqueId();
        if(!access(id) && FACTORY_COMMANDS.contains(cmd)){
            msg(p,"Use the eight shared printers until 100 points. You have "+shop.score(id)+".");
            progress(p);return;
        }
        if(shop.busyId(id)){msg(p,"Finish your print first.");return;}
        String action=args.length==0?"":args[0].toLowerCase(Locale.ROOT);
        String k=key(p);
        if(loading.contains(id)){msg(p,"Wait for your factory to open.");return;}
        switch(cmd){
            case "factory" -> factory(p,action,args);
            case "prestige" -> factory(p,"prestige",new String[]{"prestige",action});
            case "daily" -> daily(p);
            case "challenges" -> challenge(id,-1);
            case "filament" -> filament(p,args);
            case "contract" -> contract(p);
            case "fixprinter" -> repair(p,action);
            case "publish","sellprint","auction" -> list(p,cmd.equals("auction")?"auction":"design",number(args,0),0);
            case "market","trending" -> market(p,args,cmd.equals("trending"));
            case "contest" -> contest(p,args);
            case "explore" -> travel(p,action);
            case "event" -> {
                if(event<0)msg(p,"Next event in "+(nextEvent/60+1)+" min.");
                else {
                    msg(p,EVENTS[event]+" • "+remaining+"s • "+List.of("Stand in the lab","Print for double income","Print any model together","Solve the four pads","Find gold in the lab","Tap orange wool south of the lab","Print "+mystery+" together").get(event));
                    if(event==2)city.visit(p,4,224,763);
                    if(event==0||event>=3 && event<=5)travel(p,"lab");
                }
            }
            case "achievements" -> {
                msg(p,title(id)+" • Prestige "+prestige(id)+" • "+n(k+"runs")+"/25 cycle prints • "+keys(k+"medals").size()+" badges");
                keys(k+"medals").stream().skip(Math.max(0,number(args,0)-1)*10L).limit(10).forEach(s->msg(p,s));
            }
            default -> help(p);
        }
        save();
    }
}
