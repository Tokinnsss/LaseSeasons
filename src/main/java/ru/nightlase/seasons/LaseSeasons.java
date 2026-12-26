package ru.nightlase.seasons;

import org.bukkit.*;
import org.bukkit.block.data.Ageable;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import ru.nightlase.core.LaseCore;

public final class LaseSeasons extends JavaPlugin implements Listener {
    enum Season {
        SPRING("Весна", Particle.CHERRY_LEAVES,"Посевы растут быстрее"),
        SUMMER("Лето", Particle.FIREFLY,"Вечером появляются светлячки"),
        AUTUMN("Осень", Particle.ORANGE_POPLAR_LEAVES,"Ветер несёт золотые листья"),
        WINTER("Зима", Particle.SNOWFLAKE,"Рост посевов замедлен");
        final String name, note; final Particle particle;
        Season(String title,Particle effect,String note){name=title;particle=effect;this.note=note;}
        static Season parse(String s){return valueOf(s.toUpperCase(Locale.ROOT));}
    }
    private Season current;
    private World world;
    private long start;
    private int length;
    private File file;
    private long day(){return Math.floorDiv(world.getFullTime(),24000L);}
    private int elapsed(){return (int)Math.clamp(day()-start,0L,length-1L);}
    private String status(){return current.name+" · день "+(elapsed()+1)+" из "+length;}
    public void onEnable(){
        saveDefaultConfig();
        String worldName=getConfig().getString("world","");
        world=worldName.isBlank()?Bukkit.getWorlds().getFirst():Bukkit.getWorld(worldName);
        if(world==null || world.getEnvironment()!=World.Environment.NORMAL)
            throw new IllegalArgumentException("Выберите существующий обычный мир в config.yml");
        length=Math.clamp(getConfig().getInt("days-per-season",14),1,3650);
        file=new File(getDataFolder(),"calendar.yml");
        var data=new YamlConfiguration();
        try{if(file.isFile())data.load(file);}catch(Exception e){throw new IllegalStateException("calendar.yml",e);}
        current=Season.parse(data.getString("season",getConfig().getString("first-season","winter")));
        start=data.getLong("day",day());
        store();
        Bukkit.getPluginManager().registerEvents(this,this);
        Bukkit.getScheduler().runTaskTimer(this,this::pulse,20L,60L);
        getLogger().info(status());
    }
    public void onDisable(){
        if(Bukkit.getPluginManager().isPluginEnabled("LaseCore"))LaseCore.api().season("");
    }
    private void store(){
        var y=new YamlConfiguration();
        y.set("day",start);y.set("season",current.name());
        try {LaseCore.save(y,file);} catch(Exception e){getLogger().severe("calendar.yml "+e);}
        LaseCore.api().season(current.name);
        var snow=Bukkit.getPluginManager().getPlugin("LaseSnow");
        if(getConfig().getBoolean("sync-lasesnow") && snow!=null && snow.isEnabled()){
            boolean winter=current==Season.WINTER;
            if(snow.getConfig().getBoolean("enabled")!=winter)
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"lasesnow "+(winter?"on":"off"));
        }
    }
    private void change(Season next,long anchor){
        current=next;start=anchor;store();
        if(getConfig().getBoolean("weather")){
            world.setThundering(false);
            world.setStorm(current==Season.AUTUMN || current==Season.WINTER);
            world.setWeatherDuration(6000);
        }
        LaseCore.api().record("Смена сезона. "+current.name+" в мире "+world.getName());
        for(Player p:world.getPlayers())LaseCore.tell(p,"Сезоны",status()+" · "+current.note);
    }
    private void pulse(){
        long now=day();
        if(now<start){start=now;store();}
        long delta=now-start;
        if(delta>=length)change(Season.values()[(int)((current.ordinal()+delta/length)%4)],now-delta%length);
        if(!getConfig().getBoolean("particles") || current==Season.SUMMER && world.isDayTime())return;
        for(Player p:world.getPlayers()){
            var loc=p.getLocation();
            if(world.getHighestBlockYAt(loc,HeightMap.MOTION_BLOCKING_NO_LEAVES)>loc.getBlockY()+1)continue;
            p.spawnParticle(current.particle,loc.add(0,current==Season.SUMMER?1:4,0),12,5,1.4,5,0.01);
        }
    }
    @EventHandler(ignoreCancelled=true,priority=EventPriority.HIGH)
    public void growth(BlockGrowEvent event){
        if(!getConfig().getBoolean("growth") || event.getBlock().getWorld()!=world)return;
        switch(event.getBlock().getType()){
            case WHEAT,CARROTS,POTATOES,BEETROOTS -> {
                var state=event.getNewState();
                if(!(state.getBlockData() instanceof Ageable crop))return;
                if(current==Season.WINTER && ThreadLocalRandom.current().nextInt(4)==0)event.setCancelled(true);
                if(current==Season.SPRING && crop.getAge()<crop.getMaximumAge() && ThreadLocalRandom.current().nextInt(4)==0){
                    crop.setAge(crop.getAge()+1);state.setBlockData(crop);
                }
            }
            default -> {}
        }
    }
    @EventHandler public void join(PlayerJoinEvent e){
        if(e.getPlayer().getWorld()==world)LaseCore.tell(e.getPlayer(),"Сезоны",status());
    }
    public boolean onCommand(CommandSender s,Command cmd,String label,String[] args){
        if(args.length==0 || args[0].equalsIgnoreCase("status")){
            LaseCore.tell(s,"Сезоны",status()+" · "+current.note);return true;
        }
        if(!s.hasPermission("laseseasons.admin")){s.sendMessage("Недостаточно прав");return true;}
        try{
            Season target;
            if(args.length==1 && args[0].equalsIgnoreCase("next"))target=Season.values()[(current.ordinal()+1)%4];
            else if(args.length==2 && args[0].equalsIgnoreCase("set"))target=Season.parse(args[1]);
            else throw new IllegalArgumentException();
            if(target!=current)change(target,day());
            LaseCore.tell(s,"Сезоны",status());
        }catch(IllegalArgumentException e){s.sendMessage("/season next | set spring|summer|autumn|winter");}
        return true;
    }
    public List<String> onTabComplete(CommandSender s,Command cmd,String label,String[] a){
        if(!s.hasPermission("laseseasons.admin"))return List.of("status");
        if(a.length==1)return List.of("status","next","set");
        return a.length==2 && a[0].equalsIgnoreCase("set")?List.of("spring","summer","autumn","winter"):List.of();
    }
}
