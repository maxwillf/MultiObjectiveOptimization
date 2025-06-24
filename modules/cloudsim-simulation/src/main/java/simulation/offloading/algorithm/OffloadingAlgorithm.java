package simulation.offloading.algorithm;

import lombok.Data;
import org.cloudbus.cloudsim.Cloudlet;
import simulation.Simulation;
import simulation.mappers.CloudletMapper;
import simulation.mappers.SimulationMapper;
import simulation.mappers.VmMapper;
import simulation.offloading.SimulationResult;
import simulation.offloading.policy.CandidateState;
import simulation.offloading.policy.CloudletConfiguration;
import simulation.offloading.policy.MappedOffloadingPolicy;

import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

@Data
public abstract class OffloadingAlgorithm {
    public OffloadingAlgorithm(SimulationMapper mapper,String algorithmName){
        simulationMapper = mapper;
        name = algorithmName;

        final List<CloudletMapper> cloudletMapperList = getSimulationMapper().getCloudlets();
        int cloudletId = 0;
        for (CloudletMapper cloudletMapper : cloudletMapperList) {
            for (int j = 0; j < cloudletMapper.getInstances(); j++) {
                cloudlets.add(new CloudletConfiguration(cloudletMapper, cloudletId++, null));
            }
        }
    }
    private SimulationMapper simulationMapper;
    private final String name;
    private Boolean reachedTimeLimit = false;
    final List<CloudletConfiguration> cloudlets = new ArrayList<>();
    final static List<CandidateState> paretoFront = new ArrayList<>();
    abstract public void offload();


    public void run() {
        startTimer();
        offload();
    }


    public static boolean isPartialSolution(List<CloudletConfiguration> configurations){
        for (CloudletConfiguration configuration : configurations) {
            if (configuration.getGuestId() == null) {
                return true;
            }
        }
        return false;
    }

    public static boolean isDominated(CandidateState candidateState){
        SimulationResult result = candidateState.getResult();

        for (CandidateState state : paretoFront){
            SimulationResult stateResult = state.getResult();
            if(stateResult.dominates(result)){
                return true;
            }
        }
        return false;
    }

    public static void updateParetoFront(CandidateState candidateState){
        SimulationResult result = candidateState.getResult();
        paretoFront.removeIf(paretoCandidate -> result.dominates(paretoCandidate.getResult()));
        paretoFront.add(candidateState);
    }

    public static void  printParetoFront(List<CandidateState> paretoFront){
        System.out.println("Printing Pareto front:");
        for(CandidateState state : paretoFront){
            final var indent = "   ";
            final var cloudlets = state.getCloudlets();
            System.out.print("Cloudlet IDS: ");
            for(CloudletConfiguration cloudlet : cloudlets) {
                System.out.print(cloudlet.getId() + " ");
            }
            System.out.println();
            System.out.print("Guest IDS: ");
            for(CloudletConfiguration cloudlet : cloudlets) {
                System.out.print(cloudlet.getGuestId() + " ");
            }
            System.out.println();
            final var result = state.getResult();
            System.out.println("Longest Processing Time:" + result.getLongestCloudletProcessingTime());
            System.out.println("Accumulated Cost:" + result.getAccumulatedCost());
        }
    }

    public void  startTimer(){
        Integer scheduledTime = 100; // 1000 miliseconds = 1 second
        int increment = 10;
        Date now = new Date(System.currentTimeMillis());
        Timer timer = new Timer();
        int maxIncrementTimes = 3;
        for (int i = 0; i < maxIncrementTimes; i++) { // Schedule 5 tasks
            scheduledTime *= increment;
            final Integer taskTime = scheduledTime;
            final int currentIndex = i;
            timer.schedule(new TimerTask() {
                @Override
                public void run() {
                    try (FileWriter writer = new FileWriter(name + taskTime.toString() + "txt" )) {
                        List<CandidateState> copy = new ArrayList<>(paretoFront);
                        for (CandidateState candidateState : copy) {
                            SimulationResult result = candidateState.getResult();
                            writer.write(result.getLongestCloudletProcessingTime() + " " + result.getAccumulatedCost() + "\n");
                        }
                        if(currentIndex == maxIncrementTimes -1){
                            reachedTimeLimit = true;
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }, taskTime);
        }
    }

    public SimulationResult objectiveFunction(List<CloudletConfiguration> configurations){
        int guestListSize = 0;

        for(VmMapper vm : getSimulationMapper().getVms()){
            guestListSize += vm.getInstances();
        }

        List<CloudletConfiguration> simulationConfigs = configurations.stream().filter((cloudletConfiguration ->
                cloudletConfiguration.getGuestId() != null)).toList();

        List<Cloudlet> cloudlets = Simulation.runSimulation(getSimulationMapper(), new MappedOffloadingPolicy(simulationConfigs));

        Double[] guestProcessingTime = new Double[guestListSize];
        Arrays.fill(guestProcessingTime,0.0);
        SimulationResult result = new SimulationResult();
        for(Cloudlet cloudlet : cloudlets){
            guestProcessingTime[cloudlet.getGuestId()] += cloudlet.getExecFinishTime();
            result.setAccumulatedCost(result.getAccumulatedCost() + cloudlet.getProcessingCost());
            if(guestProcessingTime[cloudlet.getGuestId()] > result.getLongestCloudletProcessingTime()){
                result.setLongestCloudletProcessingTime(guestProcessingTime[cloudlet.getGuestId()]);
            }
        }

        return result;
    }
}
