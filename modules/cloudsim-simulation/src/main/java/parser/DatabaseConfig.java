package parser;

import java.io.BufferedReader;
import java.io.IOException;

public class DatabaseConfig {
    private int hostId=0;
    private int ram = 2048; //host memory (MB)
    private long storage = 1000000; //host storage
    private int bw = 10000;
    private double cost = 3.0;              // the cost of using processing in this resource
    private double costPerMem = 0.05;		// the cost of using memory in this resource
    private double costPerStorage = 0.001;	// the cost of using storage in this resource
    private double costPerBw = 0.0;			// the cost of using bw in this resource
    private String arch = "x86";      // system architecture
    private String os = "Linux";          // operating system
    private String vmm = "Xen";
    private double time_zone = 10.0;         // time zone this resource located


    public static DatabaseConfig readDatabaseConfig(BufferedReader reader) {
        try {
            String line = reader.readLine();
            String[] values = line.split(line);

            DatabaseConfig config = new DatabaseConfig();
            config.hostId = Integer.parseInt(values[0]);
            config.ram = Integer.parseInt(values[1]);
            config.storage = Integer.parseInt(values[2]);
            config.bw = Integer.parseInt(values[3]);
            config.cost = Double.parseDouble(values[4]);
            config.costPerMem = Double.parseDouble(values[5]);
            config.costPerStorage = Double.parseDouble(values[6]);
            config.costPerBw = Double.parseDouble(values[7]);
            return config;
        } catch (IOException e) {
            System.err.println("Error reading DatabaseConfig line:" + e.getMessage());
            throw new RuntimeException(e);
        }
    }
}
