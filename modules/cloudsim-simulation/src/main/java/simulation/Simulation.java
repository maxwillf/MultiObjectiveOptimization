/*
 * Title:        CloudSim Toolkit
 * Description:  CloudSim (Cloud Simulation) Toolkit for Modeling and Simulation
 *               of Clouds
 * Licence:      GPL - http://www.gnu.org/copyleft/gpl.html
 *
 * Copyright (c) 2009, The University of Melbourne, Australia
 */


package simulation;
import com.fasterxml.jackson.databind.*;
import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;
import simulation.mappers.CloudletMapper;
import simulation.mappers.DatacenterMapper;
import simulation.mappers.SimulationMapper;
import simulation.mappers.VmMapper;
import simulation.offloading.PolicyDatacenterBroker;
import simulation.offloading.policy.OffLoadingPolicy;

import java.io.FileNotFoundException;
import java.io.InputStream;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * An example showing how to create
 * scalable simulations.
 */
public class Simulation {
	public static DatacenterBroker broker;

	/** The cloudlet list. */
	private static List<Cloudlet> cloudletList;

	static int nextHostId = 0;

	static int nextPeId = 0;

	/** The vmlist. */
	private static List<Vm> vmlist;

	private static List<Vm> createVM(int userId, List<VmMapper> vms) {
		//Creates a container to store VMs. This list is passed to the broker later
		List<Vm> list = new ArrayList<>();
		//create VMs
		int nextVmId = 0;
		for (VmMapper vm: vms){
			for (int i = 0; i < vm.getInstances(); i++) {
				list.add(new Vm(nextVmId++, userId, vm.getMips(), vm.getPesNumber(), vm.getRam(),
						vm.getBw(), vm.getSize(),vm.getVmm(), new CloudletSchedulerTimeShared()));
			}
		}
		return list;
	}


	private static List<Cloudlet> createCloudlet(int userId, List<CloudletMapper> cloudlets){
		// Creates a container to store Cloudlets
		List<Cloudlet> list = new ArrayList<>();

		//cloudlet parameters
		long length = 1000;
		long fileSize = 300;
		long outputSize = 300;
		int pesNumber = 1;
		UtilizationModel utilizationModel = new UtilizationModelFull();

		int nextCloudletId = 0;
		for (CloudletMapper cloudlet: cloudlets){
			for (int i = 0; i < cloudlet.getInstances(); i++) {
				list.add(new Cloudlet(nextCloudletId++, cloudlet.getLength(), cloudlet.getPesNumber(),
						cloudlet.getFileSize(),cloudlet.getOutputSize(),utilizationModel,utilizationModel,utilizationModel));
				list.getLast().setUserId(userId);
			}
		}
		return list;
	}


	////////////////////////// STATIC METHODS ///////////////////////
	public static List<Cloudlet> runSimulation(SimulationMapper simulationMapper) {
		return runSimulation(simulationMapper,null);
	}

	public static List<Cloudlet> runSimulation(SimulationMapper simulationMapper, OffLoadingPolicy policy) {
		try{
			// before creating any entities.
			int num_user = 1;   // number of grid users
			Calendar calendar = Calendar.getInstance();
			boolean trace_flag = false;  // mean trace events

			// Initialize the CloudSim library
			CloudSim.init(num_user, calendar, trace_flag);

			//Datacenters are the resource providers in CloudSim. We need at least one of them to run a CloudSim simulation
			List<Datacenter> datacenters = createDatacenters(simulationMapper.getDatacenters());

			//Third step: Create Broker
			broker = policy == null ? new DatacenterBroker("Broker")  : new PolicyDatacenterBroker("PolicyBroker",policy);
			int brokerId = broker.getId();

			//Fourth step: Create VMs and Cloudlets and send them to broker
			vmlist = createVM(brokerId,simulationMapper.getVms()); //creating 20 vms
			cloudletList = createCloudlet(brokerId,simulationMapper.getCloudlets()); // creating 40 cloudlets

			broker.submitGuestList(vmlist);
			broker.submitCloudletList(cloudletList);

			// Fifth step: Starts the simulation
			CloudSim.startSimulation();

			// Final step: Print results when simulation is over
			List<Cloudlet> newList = broker.getCloudletReceivedList();

			CloudSim.stopSimulation();

			return newList;
		}
		catch (Exception e)
		{
			e.printStackTrace();
			Log.println("The simulation has been terminated due to an unexpected error");
			return List.of();
		}
	}



	/**
	 * Creates main() to run this example
	 */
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
			SimulationMapper simulationMapper = mapper.readValue(inputStream, SimulationMapper.class);

			final List<Cloudlet> results = runSimulation(simulationMapper);
			printCloudletList(results);

			Log.println("CloudSimExample6 finished!");
		}
		catch (Exception e)
		{
			e.printStackTrace();
			Log.println("The simulation has been terminated due to an unexpected error");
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
							peList.add(new Pe(nextPeId.getAndIncrement(),new PeProvisionerSimple(Pe.getMips())));
						}
					}));

					hosts.add(new Host(
							nextHostId.getAndIncrement(),
							new RamProvisionerSimple(hostMapper.getRam()),
							new BwProvisionerSimple(hostMapper.getBw()),
							hostMapper.getStorage(),
							peList,
							new VmSchedulerTimeShared(peList)
							));
				}
			}));

			DatacenterCharacteristics characteristics = new DatacenterCharacteristics(
					datacenter.getArch(),datacenter.getOs(),datacenter.getVmm(),
					hosts,time_zone ,datacenter.getCost(),datacenter.getCostPerMem(),
					datacenter.getCostPerStorage(), datacenter.getCostPerBw());
			// 6. Finally, we need to create a PowerDatacenter object.
			try {
				LinkedList<Storage> storageList = new LinkedList<>();	//we are not adding SAN devices by now
				datacenterList.add(new Datacenter(datacenter.getName(), characteristics, new VmAllocationPolicySimple(hosts), storageList, 0));
			} catch (Exception e) {
				e.printStackTrace();
			}
		}



		return datacenterList;
	}

	/**
	 * Prints the Cloudlet objects
	 * @param list  list of Cloudlets
	 */
	private static void printCloudletList(List<Cloudlet> list) {
		Cloudlet cloudlet;

		String indent = "    ";
		Log.println();
		Log.println("========== OUTPUT ==========");
		Log.println("Cloudlet ID" + indent + "STATUS" + indent +
				"Data center ID" + indent + "VM ID" + indent + indent + "Time" + indent + "Start Time" + indent + "Finish Time");

		DecimalFormat dft = new DecimalFormat("###.##");
        for (Cloudlet value : list) {
            cloudlet = value;
            Log.print(indent + cloudlet.getCloudletId() + indent + indent);

            if (cloudlet.getStatus() == Cloudlet.CloudletStatus.SUCCESS) {
                Log.print("SUCCESS");
                Log.println(indent + indent + cloudlet.getResourceId() + indent + indent + indent + cloudlet.getGuestId() +
                        indent + indent + indent + dft.format(cloudlet.getActualCPUTime()) +
                        indent + indent + dft.format(cloudlet.getExecStartTime()) + indent + indent + indent + dft.format(cloudlet.getExecFinishTime()));
            }
        }

	}
}
