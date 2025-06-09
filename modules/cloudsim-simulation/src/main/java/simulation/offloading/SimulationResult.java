package simulation.offloading;

import lombok.Data;

@Data
public class SimulationResult {
    public Double longestCloudletProcessingTime = 0.0;
    public Double accumulatedCost = 0.0;

    public boolean dominates(SimulationResult result){
        return (longestCloudletProcessingTime <= result.getLongestCloudletProcessingTime()
                &&
                accumulatedCost <= result.getAccumulatedCost()
                )
                &&
                (longestCloudletProcessingTime < result.getLongestCloudletProcessingTime()
                        ||
                        accumulatedCost < result.getAccumulatedCost()
                );
    }
}
