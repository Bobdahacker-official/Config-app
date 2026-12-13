package mc.bambu;

import java.nio.file.*;
import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;

// Keep large voxel lists out of unrelated players' transactions.
final class Records extends YamlConfiguration {
    private final Path folder;
    private final Set<String> dirty=new HashSet<>();
    Records(Path source) {
        folder=source.resolveSibling("makers");
        try {
            Files.createDirectories(folder);
            if(Files.exists(source) && !Files.exists(folder.resolve("imported"))) {
                load(source.toFile());
                dirty.addAll(getKeys(false));
                flush();
                Files.createFile(folder.resolve("imported"));
            }
            try(var files=Files.newDirectoryStream(folder,"*.yml")) {
                for(Path f:files) {
                    YamlConfiguration record=new YamlConfiguration();
                    record.load(f.toFile());
                    for(String key:record.getKeys(false)) super.set(key,record.get(key));
                }
            }
            dirty.clear();
        } catch(Exception ex) {throw new IllegalStateException(ex);}
    }
    @Override public void set(String key,Object value) {
        super.set(key,value);
        dirty.add(key.split("\\.",2)[0]);
    }
    void flush() {
        for(String key:dirty) {
            UUID.fromString(key);
            YamlConfiguration row=new YamlConfiguration();
            row.set(key,get(key));
            write(row,folder.resolve(key+".yml"));
        }
        dirty.clear();
    }
    static void write(YamlConfiguration yaml,Path file) {
        try {
            Path tmp=file.resolveSibling(file.getFileName()+".tmp");
            yaml.save(tmp.toFile());
            Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        } catch(Exception e) {throw new IllegalStateException(e);}
    }
}
