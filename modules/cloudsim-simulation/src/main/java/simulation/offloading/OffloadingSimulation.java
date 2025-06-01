package simulation.offloading;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;
import simulation.Simulation;
import simulation.mappers.CloudletMapper;
import simulation.mappers.DatacenterMapper;
import simulation.mappers.SimulationMapper;
import simulation.mappers.VmMapper;
import simulation.offloading.policy.CloudletConfiguration;
import simulation.offloading.policy.MappedOffloadingPolicy;
import simulation.offloading.policy.OffLoadingPolicy;

import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;


public class OffloadingSimulation {
    public static DatacenterBroker broker;

    private static SimulationMapper simulationMapper;
    /** The cloudlet list. */
    private static List<Cloudlet> cloudletList;

    /** The vmlist. */
    private static List<Vm> vmlist;

    public static void main(String[] args) {
        Log.println("Starting Simulation...");
        try {
            ObjectMapper mapper = new ObjectMapper();

            // Use the class loader to load the resource
            InputStream inputStream = Simulation.class
                    .getClassLoader()
                    .getResourceAsStream("simulation.json");

            if (inputStream == null) {
                throw new FileNotFoundException("Resource not found: config.json");
            }

            // Convert to a Map (or a POJO)
            simulationMapper = mapper.readValue(inputStream, SimulationMapper.class);

            // First step: Initialize the CloudSim package. It should be called
            // before creating any entities.

        }
        catch (Exception e)
        {
            e.printStackTrace();
            Log.println("The simulation has been terminated due to an unexpected error");
        }
    }


    public SimulationResults objectiveFunction(List<CloudletConfiguration> configurations){

        Simulation.runSimulation(simulationMapper, new MappedOffloadingPolicy(configurations));
    }

    public void branchAndBound(SimulationMapper simulationMapper) {

        final var vms = simulationMapper.getVms();
        final var cloudlets = simulationMapper.getCloudlets();
    }

}
