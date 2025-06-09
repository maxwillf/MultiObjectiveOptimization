package simulation.offloading.policy;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import simulation.offloading.SimulationResult;

import java.util.ArrayList;
import java.util.List;

@Data
@RequiredArgsConstructor
public class CandidateState {

    private final Integer currentCandidate;
    private final List<CloudletConfiguration> cloudlets;
    private SimulationResult result;
    private String configKey;

    public static CandidateState createCandidate(CandidateState state, int cloudletIndex, int guestId){
        List<CloudletConfiguration> cloudlets = state.getCloudlets();
        List<CloudletConfiguration> copiedCloudlets = new ArrayList<>();
        for (int i = 0; i < cloudlets.size(); i++) {
            final CloudletConfiguration baseCloudlet = cloudlets.get(i);
            if(i == cloudletIndex){
                copiedCloudlets.add(new CloudletConfiguration(baseCloudlet,baseCloudlet.getId(),guestId));
            }
            else {
                copiedCloudlets.add(new CloudletConfiguration(baseCloudlet,baseCloudlet.getId(),baseCloudlet.getGuestId()));
            }
        }

       // return new CandidateState(cloudletIndex+1, copiedCloudlets,state.getResult());
        return new CandidateState(cloudletIndex+1, copiedCloudlets);
    }


    public String key(){
        if(configKey != null){
            return configKey;
        }

        StringBuilder stringBuilder = new StringBuilder();
        for(CloudletConfiguration cloudlet : cloudlets){
           stringBuilder.append(cloudlet.getId());
            stringBuilder.append(cloudlet.getGuestId());
        }
        configKey = stringBuilder.toString();
        return configKey;
    }

    public boolean equals(CandidateState b){
        return key().equals(b.key());
    }
}

