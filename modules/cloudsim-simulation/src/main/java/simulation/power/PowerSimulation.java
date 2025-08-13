/*
 * Title:        CloudSim Toolkit
 * Description:  CloudSim (Cloud Simulation) Toolkit for Modeling and Simulation
 *               of Clouds
 * Licence:      GPL - http://www.gnu.org/copyleft/gpl.html
 *
 * Copyright (c) 2009, The University of Melbourne, Australia
 */


package simulation.power;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.builders.tables.CloudletsTableBuilder;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.Datacenter;
import org.cloudsimplus.datacenters.DatacenterCharacteristics;
import org.cloudsimplus.datacenters.DatacenterCharacteristicsSimple;
import org.cloudsimplus.datacenters.DatacenterSimple;
import org.cloudsimplus.hosts.Host;
import org.cloudsimplus.hosts.HostSimple;
import org.cloudsimplus.power.models.PowerModelHostSimple;
import org.cloudsimplus.resources.PeSimple;
import org.cloudsimplus.utilizationmodels.UtilizationModelFull;
import org.cloudsimplus.vms.VmSimple;
import simulation.mappers.CloudletMapper;
import simulation.mappers.DatacenterMapper;
import simulation.mappers.SimulationMapper;
import simulation.mappers.VmMapper;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.schedulers.vm.VmSchedulerTimeShared;

import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;


/**
 * An example showing how to create
 * scalable simulations.
 */
public class PowerSimulation {

	public static CloudSimPlus simulation;
	public static DatacenterBrokerSimple broker;
	/** The cloudlet list. */
	private static List<Cloudlet> cloudletList;
	private static List<Host> hostList;

	private static final double schedulingInterval = 0.5;
	private static final double HOST_START_UP_DELAY = 5;
	private static final double HOST_SHUT_DOWN_DELAY = 3;

	/** The vmlist. */
	private static List<VmSimple> vmlist;

	private static List<VmSimple> createVM( List<VmMapper> vms) {
		//Creates a container to store VMs. This list is passed to the broker later
		List<VmSimple> list = new ArrayList<>();
		//create VMs
		int nextVmId = 0;
		for (VmMapper vm: vms){
			for (int i = 0; i < vm.getInstances(); i++) {
				VmSimple vmSimple = new VmSimple(nextVmId++, vm.getMips(), vm.getPesNumber());
				vmSimple.setRam(vm.getRam()).setSize(vm.getSize()).enableUtilizationStats();
				list.add(vmSimple);
//				list.add( vm.getRam(),
//						vm.getBw(), vm.getSize(),vm.getVmm(), new CloudletSchedulerTimeShared()));
			}
		}
		return list;
	}


	private static void createDelayedCloudlets(int userId, List<CloudletMapper> cloudlets){
//		// Creates a container to store Cloudlets
//		double simulationMaxTime = 3; //  seconds
//		List<Cloudlet> list = new ArrayList<>();
//
//		//cloudlet parameters
//		UtilizationModel utilizationModel = new UtilizationModelFull();
//
//		int nextCloudletId = 0;
//		CloudletMapper cloudlet = cloudlets.getFirst();
//		int totalCloudlets = cloudlet.getInstances();
//		int steps = 10;
//		int currentCloudletInstances = totalCloudlets / steps;
//		double currentCloudletDelay = simulationMaxTime / steps;
//		while(currentCloudletInstances <= totalCloudlets){
//			final Cloudlet newCloudlet = new Cloudlet(nextCloudletId++, cloudlet.getLength(), cloudlet.getPesNumber(),
//					cloudlet.getFileSize(),cloudlet.getOutputSize(),utilizationModel,utilizationModel,utilizationModel);
//			for (int i = 0; i < currentCloudletInstances; i++) {
//				CloudSim.send(broker.getId(),broker.getId(),currentCloudletDelay, CloudActionTags.CLOUDLET_SUBMIT, cloudlet);
//			}
//			currentCloudletInstances += totalCloudlets / steps;
//			currentCloudletDelay += simulationMaxTime / steps;
//
//		}
	}

	private static List<Cloudlet> createCloudlet(List<CloudletMapper> cloudlets){
		// Creates a container to store Cloudlets
		List<Cloudlet> list = new ArrayList<>();

		int nextCloudletId = 0;
		for (CloudletMapper cloudlet: cloudlets){
			for (int i = 0; i < cloudlet.getInstances(); i++) {
				final var cloudletSimple = new CloudletSimple(nextCloudletId++, cloudlet.getLength(), cloudlet.getPesNumber())
								.setFileSize(cloudlet.getFileSize())
						.setOutputSize(cloudlet.getOutputSize())
						.setUtilizationModelCpu(new UtilizationModelFull())
						.setUtilizationModelRam(new UtilizationModelFull())
						.setUtilizationModelBw(new UtilizationModelFull());
				list.add(cloudletSimple);
			}
		}
		return list;
	}



	public static List<Cloudlet> runSimulation(SimulationMapper simulationMapper) {
		try{

			simulation = new CloudSimPlus();
			broker = new DatacenterBrokerSimple(simulation);
			broker.setShutdownWhenIdle(false);

			//Datacenters are the resource providers in CloudSim. We need at least one of them to run a CloudSim simulation
			createDatacenters(simulationMapper.getDatacenters());

			//Fourth step: Create VMs and Cloudlets and send them to broker
			vmlist = createVM(simulationMapper.getVms()); //creating 20 vms
			cloudletList = createCloudlet(simulationMapper.getCloudlets()); // creating 40 cloudlets

			broker.submitVmList(vmlist);
			broker.submitCloudletList(cloudletList);
			//createDelayedCloudlets(simulationMapper.getCloudlets());

			simulation.start();

			// Final step: Print results when simulation is over
			List<Cloudlet> cloudletFinishedList = broker.getCloudletFinishedList();

			cloudletList.forEach(cl -> {
				System.out.println("Cloudlet " + cl.getUid() + " Status: " + cl.getStatus());
			});
//			for(PowerDatacenter powerDatacenter: datacenters){
//				final List<PowerHost> hostList = powerDatacenter.getHostList();
//
//				for (PowerHost host : hostList){
//					final var history = host.getStateHistory();
//					double energy = host.getPower(); // in kWh
//					//System.out.printf("Time: %.1f s | Energy: %.6f kWh%n", currentTime + step, energy);
//				}
//			}

			new CloudletsTableBuilder(cloudletFinishedList).build();
			return cloudletFinishedList;
		}
		catch (Exception e)
		{
			e.printStackTrace();
//			Log.println("The simulation has been terminated due to an unexpected error");
			return List.of();
		}
	}



	/**
	 * Creates main() to run this example
	 */
	public static void main(String[] args) {
//		Log.println("Starting Simulation...");
		try {
			ObjectMapper mapper = new ObjectMapper();

			// Use the class loader to load the resource
			InputStream inputStream = PowerSimulation.class
					.getClassLoader()
					.getResourceAsStream("config.json");

			if (inputStream == null) {
				throw new FileNotFoundException("Resource not found: config.json");
			}

			// Convert to a Map (or a POJO)
			SimulationMapper simulationMapper = mapper.readValue(inputStream, SimulationMapper.class);

			final List<Cloudlet> results = runSimulation(simulationMapper);
//			printCloudletList(results);

//			Log.println("CloudSimExample6 finished!");
		}
		catch (Exception e)
		{
			e.printStackTrace();
//			Log.println("The simulation has been terminated due to an unexpected error");
		}
	}


	private static List<Datacenter> createDatacenters(List<DatacenterMapper> datacenterMappers){

		final double time_zone = 10.0;         // time zone this resource located
		AtomicInteger nextHostId = new AtomicInteger();
		AtomicInteger nextPeId = new AtomicInteger();
		List<Datacenter> datacenterList = new ArrayList<>();

		for(DatacenterMapper datacenter : datacenterMappers){
			List<Host> hosts = new ArrayList<>();
			final var hostMappers = datacenter.getHosts();
			hostMappers.forEach((hostMapper -> {
				for (int i = 0; i < hostMapper.getInstances(); i++) {
					List<Pe> peList = new ArrayList<>();


					hostMapper.getPeList().forEach((Pe -> {
						for (int j = 0; j < Pe.getInstances(); j++) {
							peList.add(new PeSimple(Pe.getMips()));
						}
					}));

					final PowerModelHostSimple  powerModel;
					switch (datacenter.getName()) {
						case "Edge" -> powerModel = getEspPowerModel();
						case "Fog" -> powerModel = getRPiPowerModel();
						case "Cloud" -> powerModel = getVMPowerModel();
						default -> powerModel = getVMPowerModel();
					}

					final var host = new HostSimple(hostMapper.getRam(), hostMapper.getBw(), hostMapper.getStorage(), peList);
					host.setVmScheduler(new VmSchedulerTimeShared());
					host.setPowerModel(powerModel);
					host.setId(nextHostId.getAndIncrement());
					host.enableUtilizationStats();
					host.setStartupDelay(HOST_START_UP_DELAY)
							.setShutDownDelay(HOST_SHUT_DOWN_DELAY);
					hosts.add(host);
				}
			}));

			DatacenterCharacteristics characteristics = new DatacenterCharacteristicsSimple(
					datacenter.getCost(),datacenter.getCostPerMem(),
					datacenter.getCostPerStorage(), datacenter.getCostPerBw());
			// 6. Finally, we need to create a PowerDatacenter object.
			try {
				datacenterList.add(new DatacenterSimple(simulation, hosts)
						.setSchedulingInterval(schedulingInterval));
			} catch (Exception e) {
				e.printStackTrace();
			}
		}


		return datacenterList;
	}

//	/**
//	 * Prints the Cloudlet objects
//	 * @param list  list of Cloudlets
//	 */
//	private static void printCloudletList(List<Cloudlet> list) {
//		Cloudlet cloudlet;
//
//		String indent = "    ";
//		Log.println();
//		Log.println("========== OUTPUT ==========");
//		Log.println("Cloudlet ID" + indent + "STATUS" + indent +
//				"Data center ID" + indent + "VM ID" + indent + indent + "Time" + indent + "Start Time" + indent + "Finish Time");
//
//		DecimalFormat dft = new DecimalFormat("###.##");
//        for (Cloudlet value : list) {
//            cloudlet = value;
//            Log.print(indent + cloudlet.getCloudletId() + indent + indent);
//
//            if (cloudlet.getStatus() == Cloudlet.CloudletStatus.SUCCESS) {
//                Log.print("SUCCESS");
//                Log.println(indent + indent + cloudlet.getResourceId() + indent + indent + indent + cloudlet.getGuestId() +
//                        indent + indent + indent + dft.format(cloudlet.getActualCPUTime()) +
//                        indent + indent + dft.format(cloudlet.getExecStartTime()) + indent + indent + indent + dft.format(cloudlet.getExecFinishTime()));
//            }
//        }
//
//	}


	public static PowerModelHostSimple getEspPowerModel() {
//		double maxPowerWatts = 0.53;    // Max power in watts
//		double staticPowerWatts = 0.2;// Idle (baseline) power in watts
		double maxPowerWatts = 1.53;    // Max power in watts
		double staticPowerWatts = 1.2;// Idle (baseline) power in watts
		return new PowerModelHostSimple(maxPowerWatts,staticPowerWatts);
	}
	public static PowerModelHostSimple getRPiPowerModel() {
		double maxPowerWatts = 5.1;    // Max power in watts
		double staticPowerWatts = 2.5;// Idle (baseline) power in watts
		return new PowerModelHostSimple(maxPowerWatts,staticPowerWatts);
	}

	public static PowerModelHostSimple getVMPowerModel() {
		double maxPowerWatts = 200;    // Max power in watts
		double staticPowerWatts = 90;// Idle (baseline) power in watts
		return new PowerModelHostSimple(maxPowerWatts,staticPowerWatts);
	}

//	private void printHostsCpuUtilizationAndPowerConsumption() {
//		System.out.println();
//		for (final Host host : sim) {
//			printHostCpuUtilizationAndPowerConsumption(host);
//		}
//		System.out.println();
//	}
//
//	private void printHostCpuUtilizationAndPowerConsumption(final Host host) {
//		final HostResourceStats cpuStats = host.getCpuUtilizationStats();
//
//		//The total Host's CPU utilization for the time specified by the map key
//		final double utilizationPercentMean = cpuStats.getMean();
//		final double watts = host.getPowerModel().getPower(utilizationPercentMean);
//		System.out.printf(
//				"Host %2d CPU Usage mean: %6.1f%% | Power Consumption mean: %8.0f W%n",
//				host.getId(), utilizationPercentMean * 100, watts);
//	}

}
