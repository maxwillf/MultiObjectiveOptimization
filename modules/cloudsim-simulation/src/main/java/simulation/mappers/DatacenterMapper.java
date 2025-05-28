package simulation.mappers;

import lombok.Data;

import java.util.ArrayList;

@Data
public class DatacenterMapper {
    private String name;
    private String vmm;
    private String os;
    private String arch;
    private Double cost;
    private Double costPerMem;
    private Double costPerStorage;
    private Double costPerBw;
    private ArrayList<HostMapper> hosts;
}