package simulation.mappers;

import lombok.Data;

import java.util.ArrayList;

@Data
public class HostMapper {
    private int ram;
    private int bw;
    private int storage;
    private ArrayList<PEMapper> peList;
    private int instances = 1;
}
