package parser;

import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;

import java.io.BufferedReader;
import java.io.IOException;

public class VmConfig {
    int hostId=0;
    int mips=1000;
    int ram = 2048; //host memory (MB)
    long storage = 1000000; //host storage
    int bw = 10000;

    public static VmConfig readVmConfig(BufferedReader reader) {
        try {
            String line = reader.readLine();
            String[] values = line.split(line);

            VmConfig config = new VmConfig();
            config.hostId = Integer.parseInt(values[0]);
            config.mips = Integer.parseInt(values[1]);
            config.ram = Integer.parseInt(values[2]);
            config.storage = Integer.parseInt(values[3]);
            config.bw = Integer.parseInt(values[4]);
            return config;
        } catch (IOException e) {
            System.err.println("Error reading DatabaseConfig line:" + e.getMessage());
            throw new RuntimeException(e);
        }
    }
}
