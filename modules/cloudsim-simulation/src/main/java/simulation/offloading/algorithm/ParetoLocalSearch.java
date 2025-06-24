package simulation.offloading.algorithm;

import simulation.mappers.SimulationMapper;
import simulation.mappers.VmMapper;
import simulation.offloading.SimulationResult;
import simulation.offloading.policy.CandidateState;
import simulation.offloading.policy.CloudletConfiguration;

import java.util.*;

public class ParetoLocalSearch extends OffloadingAlgorithm {

    Set<String> visitedMap = new HashSet<>();
    public ParetoLocalSearch(SimulationMapper simulation){
        super(simulation,"PLS");
    }

    public void offload() {
        final var vms = getSimulationMapper().getVms();

        final List<CandidateState> candidateStateList = new ArrayList<>();
        candidateStateList.add(generateInitialSolution(vms));
        while(!candidateStateList.isEmpty()){
            CandidateState candidate = candidateStateList.getLast();
            visitedMap.add(candidate.key());
            candidateStateList.removeLast();
            SimulationResult candidateEval = candidate.getResult() != null ? candidate.getResult() : objectiveFunction(candidate.getCloudlets());
            candidate.setResult(candidateEval);
            if(!isDominated(candidate) ){
                    updateParetoFront(candidate);
                    candidateStateList.addAll(getNeighborhood(candidate,vms));
            }
        }
        printParetoFront(paretoFront);
    }

    public  CandidateState generateInitialSolution(List<VmMapper> vms){
        final List<CandidateState> candidateList = new ArrayList<>();
        int guestListSize = 0;
        for (VmMapper vm : vms) {
            guestListSize += vm.getInstances();
        }

        CandidateState candidateState = new CandidateState(0,cloudlets);
        Random random = new Random();
        for(CloudletConfiguration cloudletConfiguration : cloudlets){
            candidateState = CandidateState.createCandidate(candidateState,cloudletConfiguration.getId(), random.nextInt(guestListSize));
        }

        return candidateState;
    }

    public  List<CandidateState> getNeighborhood(CandidateState state, List<VmMapper> vms){
        List<CloudletConfiguration> cloudletConfigurations = state.getCloudlets();
        List<CandidateState> candidateList = new ArrayList<>();

        for(CloudletConfiguration cloudlet : cloudletConfigurations){
            int currentVmId = 0;
            for (VmMapper vm : vms) {
                for (int j = 0; j < vm.getInstances(); j++) {
                    candidateList.add(CandidateState.createCandidate(state,cloudlet.getId(),currentVmId++));
                }
            }
        }

        candidateList = candidateList.stream().filter((CandidateState candidate) -> {
           if(visitedMap.contains(candidate.key())) return false;
           SimulationResult eval = objectiveFunction(candidate.getCloudlets());
           candidate.setResult(eval);
           return !state.getResult().dominates(eval);
        }).toList();

        return candidateList;
    }

}
