package simulation.offloading.algorithm;

import org.cloudbus.cloudsim.Cloudlet;
import simulation.Simulation;
import simulation.mappers.CloudletMapper;
import simulation.mappers.SimulationMapper;
import simulation.mappers.VmMapper;
import simulation.offloading.SimulationResult;
import simulation.offloading.policy.CandidateState;
import simulation.offloading.policy.CloudletConfiguration;
import simulation.offloading.policy.MappedOffloadingPolicy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BranchAndBound extends OffloadingAlgorithm {

    public BranchAndBound(SimulationMapper simulation){
        super(simulation);
    }

    public void run() {

        final var vms = getSimulationMapper().getVms();

        final List<CandidateState> candidateStateList = new ArrayList<>();
        candidateStateList.add(new CandidateState(0,cloudlets));
        while(!candidateStateList.isEmpty()){
            CandidateState candidate = candidateStateList.getLast();
            candidateStateList.removeLast();
            boolean isPartial = isPartialSolution(candidate.getCloudlets());
            SimulationResult candidateEval = objectiveFunction(candidate.getCloudlets());
            candidate.setResult(candidateEval);
            if(!isDominated(candidate) ){
                if(!isPartial){
                    updateParetoFront(candidate);
                }
                else {
                    candidateStateList.addAll(getCandidates(candidate,vms));
                }
            }
        }
        printParetoFront(paretoFront);
    }


    public  List<CandidateState> getCandidates(CandidateState state, List<VmMapper> vms){
        int currentCandidate = state.getCurrentCandidate();
        final CloudletConfiguration cloudlet = state.getCloudlets().get(currentCandidate);
        final List<CandidateState> candidateList = new ArrayList<>();
        int currentVmId = 0;
        for (VmMapper vm : vms) {
            for (int j = 0; j < vm.getInstances(); j++) {
                candidateList.add( CandidateState.createCandidate(state,state.getCurrentCandidate(),currentVmId++));
            }
        }

        return candidateList;
    }

}
