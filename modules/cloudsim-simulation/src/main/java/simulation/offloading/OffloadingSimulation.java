package simulation.offloading;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.cloudbus.cloudsim.*;
import simulation.Simulation;
import simulation.mappers.CloudletMapper;
import simulation.mappers.SimulationMapper;
import simulation.mappers.VmMapper;
import simulation.offloading.algorithm.BranchAndBound;
import simulation.offloading.algorithm.ParetoLocalSearch;
import simulation.offloading.policy.CandidateState;
import simulation.offloading.policy.CloudletConfiguration;
import simulation.offloading.policy.MappedOffloadingPolicy;

import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;


public class OffloadingSimulation {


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
            Log.disable();
            SimulationMapper simulationMapper = mapper.readValue(inputStream, SimulationMapper.class);
            //long startBnB = System.currentTimeMillis();
            //System.out.println("Running Branch and Bound");
            //BranchAndBound algorithm = new BranchAndBound(simulationMapper);
            //algorithm.run();
            //long endBnB = System.currentTimeMillis();
            NumberFormat formatter = new DecimalFormat("#0.00000");
            //System.out.println("Branch and Bound Execution time is " + formatter.format((endBnB - startBnB) / 1000d) + " seconds");

            long startPLS = System.currentTimeMillis();
            System.out.println("Running Pareto Local Search");
            ParetoLocalSearch plsAlgorithm = new ParetoLocalSearch(simulationMapper);
            plsAlgorithm.run();
            long endPLS = System.currentTimeMillis();

            System.out.println("Pareto Local Search Execution time is " + formatter.format((endPLS - startPLS) / 1000d) + " seconds");

        }
        catch (Exception e)
        {
            e.printStackTrace();
            Log.println("The simulation has been terminated due to an unexpected error");
        }
    }





}
