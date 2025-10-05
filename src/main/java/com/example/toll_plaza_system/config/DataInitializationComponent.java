package com.example.toll_plaza_system.config;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.entity.VehicleType;
import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.repository.TollRateRepository;
import com.example.toll_plaza_system.repository.TransactionRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.repository.RoleRepository;
import com.example.toll_plaza_system.entity.Role;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Component
@org.springframework.core.annotation.Order(2) 
public class DataInitializationComponent implements CommandLineRunner {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private TollPlazaRepository tollPlazaRepository;
    
    @Autowired
    private TollRateRepository tollRateRepository;
    
    @Autowired
    private VehicleRepository vehicleRepository;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private RoleRepository roleRepository;
    
    @Autowired
    private com.example.toll_plaza_system.repository.SupportTicketRepository supportTicketRepository;
    
    @Autowired
    private com.example.toll_plaza_system.repository.TicketResponseRepository ticketResponseRepository;


    @Autowired(required = false)
    private WebServerApplicationContext webServerApplicationContext;
    
    @Override
    public void run(String... args) throws Exception {
        System.out.println("🚀 Starting Data Initialization...");
        
        try {
            long userCount = userRepository.count();
            long tollPlazaCount = tollPlazaRepository.count();
            
            System.out.println("📊 Current Data Count:");
            System.out.println("  Users: " + userCount);
            System.out.println("  Toll Plazas: " + tollPlazaCount);
            System.out.println("  Vehicles: " + vehicleRepository.count());
            System.out.println("  Transactions: " + transactionRepository.count());
            
            if (userCount == 0 || tollPlazaCount == 0) {
                System.out.println("🔄 Initializing test data...");
                initializeTestData();  
                System.out.println("ℹ️  Test data initialization completed.");
            } else {
                System.out.println("ℹ️  Data already exists, skipping initialization.");
            }
            
            printTestData();
            printApiEndpoints();
            
        } catch (Exception e) {
            System.err.println("❌ Error during data initialization: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    @Transactional
    private void initializeTestData() {
        System.out.println("  🏷️ Creating roles...");
        Role userRole = roleRepository.findByName("ROLE_USER").orElse(null);
        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElse(null);
        
        if (userRole == null) {
            userRole = new Role("ROLE_USER", "Standard user role");
            userRole = roleRepository.save(userRole);
            System.out.println("    ✓ Created ROLE_USER");
        }
        
        if (adminRole == null) {
            adminRole = new Role("ROLE_ADMIN", "Administrator role");
            adminRole = roleRepository.save(adminRole);
            System.out.println("    ✓ Created ROLE_ADMIN");
        }
        
        System.out.println("  📝 Creating users...");

        User adminUser = null;
        if (!userRepository.existsByUsername("budhemiraj26@gmail.com")) {
            adminUser = new User("budhemiraj26@gmail.com", passwordEncoder.encode("india@11"), "budhemiraj26@gmail.com", "Miraj Manoj Budhe");
            adminUser.setEnabled(true);
            adminUser = userRepository.save(adminUser);
            System.out.println("    ✓ Created SINGLE ADMIN account for Miraj Budhe (budhemiraj26@gmail.com) with full system access");
        } else {
            adminUser = userRepository.findByUsername("budhemiraj26@gmail.com").orElse(null);
            System.out.println("    ⚠️ Admin account for Miraj Budhe already exists - using existing account");
        }

        User user1 = new User("johndoe", passwordEncoder.encode("password123"), "john.doe@email.com", "John Doe");
        User user2 = new User("janesmith", passwordEncoder.encode("password123"), "jane.smith@email.com", "Jane Smith");
        User user3 = new User("mikejohnson", passwordEncoder.encode("password123"), "mike.johnson@email.com", "Mike Johnson");

        User testUser = new User("budhemiraj1006", passwordEncoder.encode("testpassword123"), "budhemiraj1006@gmail.com", "Miraj Test Account");
        testUser.setEnabled(true);
        
        user1 = userRepository.save(user1);
        user2 = userRepository.save(user2);
        user3 = userRepository.save(user3);
        testUser = userRepository.save(testUser);

        System.out.println("  👤 Assigning roles to users...");

        Role freshUserRole = roleRepository.findByName("ROLE_USER").orElse(userRole);
        Role freshAdminRole = roleRepository.findByName("ROLE_ADMIN").orElse(adminRole);

        if (freshAdminRole != null && adminUser != null) {
            adminUser.getRoles().clear();
            adminUser.getRoles().add(freshAdminRole);
            System.out.println("    ✅ Assigned ROLE_ADMIN to Miraj Budhe's admin account");
        }

        if (freshUserRole != null) {
            user1.getRoles().clear();
            user1.getRoles().add(freshUserRole);
            user2.getRoles().clear();
            user2.getRoles().add(freshUserRole);
            user3.getRoles().clear();
            user3.getRoles().add(freshUserRole);
            testUser.getRoles().clear();
            testUser.getRoles().add(freshUserRole);
        }

        if (adminUser != null) userRepository.save(adminUser);
        userRepository.save(user1);
        userRepository.save(user2);
        userRepository.save(user3);
        userRepository.save(testUser);
        System.out.println("    ✅ Created " + userRepository.count() + " users with roles");
        
        System.out.println("  🏢 Creating comprehensive Maharashtra toll plazas...");


        TollPlaza tollPlaza1 = new TollPlaza("Khandala Toll Plaza", "Khandala, Maharashtra", "Mumbai-Pune Expressway");
        tollPlaza1.setRate(new BigDecimal("145.00"));
        tollPlaza1.setState("Maharashtra");
        
        TollPlaza tollPlaza2 = new TollPlaza("Talegaon Toll Plaza", "Talegaon Dabhade, Maharashtra", "Mumbai-Pune Expressway");
        tollPlaza2.setRate(new BigDecimal("140.00"));
        tollPlaza2.setState("Maharashtra");
        
        TollPlaza tollPlaza3 = new TollPlaza("Khalapur Toll Plaza", "Khalapur, Maharashtra", "Mumbai-Pune Expressway");
        tollPlaza3.setRate(new BigDecimal("135.00"));
        tollPlaza3.setState("Maharashtra");

        TollPlaza tollPlaza4 = new TollPlaza("Khed Toll Plaza", "Khed, Maharashtra", "NH-50");
        tollPlaza4.setRate(new BigDecimal("65.00"));
        tollPlaza4.setState("Maharashtra");
        
        TollPlaza tollPlaza5 = new TollPlaza("Narayangaon Toll Plaza", "Narayangaon, Maharashtra", "NH-50");
        tollPlaza5.setRate(new BigDecimal("60.00"));
        tollPlaza5.setState("Maharashtra");

        TollPlaza tollPlaza6 = new TollPlaza("Mahad Toll Plaza", "Mahad, Maharashtra", "NH-66");
        tollPlaza6.setRate(new BigDecimal("85.00"));
        tollPlaza6.setState("Maharashtra");
        
        TollPlaza tollPlaza7 = new TollPlaza("Chiplun Toll Plaza", "Chiplun, Maharashtra", "NH-66");
        tollPlaza7.setRate(new BigDecimal("75.00"));
        tollPlaza7.setState("Maharashtra");

        TollPlaza tollPlaza8 = new TollPlaza("Yavat Toll Plaza", "Yavat, Maharashtra", "NH-65");
        tollPlaza8.setRate(new BigDecimal("55.00"));
        tollPlaza8.setState("Maharashtra");
        
        TollPlaza tollPlaza9 = new TollPlaza("Osmanabad Toll Plaza", "Osmanabad, Maharashtra", "NH-65");
        tollPlaza9.setRate(new BigDecimal("50.00"));
        tollPlaza9.setState("Maharashtra");
 
        TollPlaza tollPlaza10 = new TollPlaza("Wardha Toll Plaza", "Wardha, Maharashtra", "NH-44");
        tollPlaza10.setRate(new BigDecimal("65.00"));
        tollPlaza10.setState("Maharashtra");
        
        TollPlaza tollPlaza11 = new TollPlaza("Yavatmal Toll Plaza", "Yavatmal, Maharashtra", "NH-44");
        tollPlaza11.setRate(new BigDecimal("60.00"));
        tollPlaza11.setState("Maharashtra");

        TollPlaza tollPlaza12 = new TollPlaza("Bhiwandi Toll Plaza", "Bhiwandi, Maharashtra", "NH-48");
        tollPlaza12.setRate(new BigDecimal("90.00"));
        tollPlaza12.setState("Maharashtra");
        
        TollPlaza tollPlaza13 = new TollPlaza("Dahisar Toll Plaza", "Dahisar, Maharashtra", "NH-48");
        tollPlaza13.setRate(new BigDecimal("95.00"));
        tollPlaza13.setState("Maharashtra");

        TollPlaza tollPlaza14 = new TollPlaza("Aurangabad Toll Plaza", "Aurangabad, Maharashtra", "NH-211");
        tollPlaza14.setRate(new BigDecimal("45.00"));
        tollPlaza14.setState("Maharashtra");
        
        TollPlaza tollPlaza15 = new TollPlaza("Jalna Toll Plaza", "Jalna, Maharashtra", "NH-211");
        tollPlaza15.setRate(new BigDecimal("40.00"));
        tollPlaza15.setState("Maharashtra");

        TollPlaza tollPlaza16 = new TollPlaza("Kolhapur Toll Plaza", "Kolhapur, Maharashtra", "NH-4");
        tollPlaza16.setRate(new BigDecimal("55.00"));
        tollPlaza16.setState("Maharashtra");

        TollPlaza tollPlaza17 = new TollPlaza("Satara Toll Plaza", "Satara, Maharashtra", "NH-4");
        tollPlaza17.setRate(new BigDecimal("50.00"));
        tollPlaza17.setState("Maharashtra");

        TollPlaza tollPlaza18 = new TollPlaza("Sinner Toll Plaza", "Sinner, Maharashtra", "NH-60");
        tollPlaza18.setRate(new BigDecimal("45.00"));
        tollPlaza18.setState("Maharashtra");

        TollPlaza tollPlaza19 = new TollPlaza("Amravati Toll Plaza", "Amravati, Maharashtra", "NH-53");
        tollPlaza19.setRate(new BigDecimal("50.00"));
        tollPlaza19.setState("Maharashtra");

        TollPlaza tollPlaza20 = new TollPlaza("Kasara Toll Plaza", "Kasara, Maharashtra", "NH-160");
        tollPlaza20.setRate(new BigDecimal("70.00"));
        tollPlaza20.setState("Maharashtra");


        TollPlaza tollPlaza21 = new TollPlaza("Gurgaon Toll Plaza", "Gurgaon, Haryana", "NH-8");
        tollPlaza21.setRate(new BigDecimal("95.00"));
        tollPlaza21.setState("Haryana");

        TollPlaza tollPlaza22 = new TollPlaza("Hosur Toll Plaza", "Hosur, Tamil Nadu", "NH-44");
        tollPlaza22.setRate(new BigDecimal("85.00"));
        tollPlaza22.setState("Tamil Nadu");

        TollPlaza tollPlaza23 = new TollPlaza("Palwal Toll Plaza", "Palwal, Haryana", "Yamuna Expressway");
        tollPlaza23.setRate(new BigDecimal("120.00"));
        tollPlaza23.setState("Haryana");

        TollPlaza tollPlaza24 = new TollPlaza("Nadiad Toll Plaza", "Nadiad, Gujarat", "NH-8");
        tollPlaza24.setRate(new BigDecimal("75.00"));
        tollPlaza24.setState("Gujarat");

        TollPlaza tollPlaza25 = new TollPlaza("Sultanpur Toll Plaza", "Sultanpur, Uttar Pradesh", "Lucknow-Agra Expressway");
        tollPlaza25.setRate(new BigDecimal("100.00"));
        tollPlaza25.setState("Uttar Pradesh");

        TollPlaza tollPlaza26 = new TollPlaza("Vashi Toll Plaza", "Vashi, Maharashtra", "NH-4");
        tollPlaza26.setRate(new BigDecimal("75.00"));
        tollPlaza26.setState("Maharashtra");
        
        TollPlaza tollPlaza27 = new TollPlaza("Airoli Toll Plaza", "Airoli, Maharashtra", "NH-3");
        tollPlaza27.setRate(new BigDecimal("45.00"));
        tollPlaza27.setState("Maharashtra");
        
        TollPlaza tollPlaza28 = new TollPlaza("Mulund Toll Plaza", "Mulund, Maharashtra", "NH-3");
        tollPlaza28.setRate(new BigDecimal("45.00"));
        tollPlaza28.setState("Maharashtra");
        
        TollPlaza tollPlaza29 = new TollPlaza("Bandra Worli Sea Link", "Bandra, Maharashtra", "Sea Link");
        tollPlaza29.setRate(new BigDecimal("85.00"));
        tollPlaza29.setState("Maharashtra");
        
        TollPlaza tollPlaza30 = new TollPlaza("Panvel Toll Plaza", "Panvel, Maharashtra", "NH-4");
        tollPlaza30.setRate(new BigDecimal("70.00"));
        tollPlaza30.setState("Maharashtra");
        
        TollPlaza tollPlaza31 = new TollPlaza("Kharghar Toll Plaza", "Kharghar, Maharashtra", "NH-4");
        tollPlaza31.setRate(new BigDecimal("55.00"));
        tollPlaza31.setState("Maharashtra");
        
        TollPlaza tollPlaza32 = new TollPlaza("Kalamboli Toll Plaza", "Kalamboli, Maharashtra", "NH-4");
        tollPlaza32.setRate(new BigDecimal("50.00"));
        tollPlaza32.setState("Maharashtra");
        
        TollPlaza tollPlaza33 = new TollPlaza("Borghat Toll Plaza", "Borghat, Maharashtra", "NH-222");
        tollPlaza33.setRate(new BigDecimal("80.00"));
        tollPlaza33.setState("Maharashtra");
        
        TollPlaza tollPlaza34 = new TollPlaza("Nagpur Toll Plaza", "Nagpur, Maharashtra", "NH-44");
        tollPlaza34.setRate(new BigDecimal("70.00"));
        tollPlaza34.setState("Maharashtra");
        
        TollPlaza tollPlaza35 = new TollPlaza("Nashik Toll Plaza", "Nashik, Maharashtra", "NH-50");
        tollPlaza35.setRate(new BigDecimal("60.00"));
        tollPlaza35.setState("Maharashtra");

        TollPlaza tollPlaza36 = new TollPlaza("DND Flyway", "Noida, Uttar Pradesh", "DND Flyway");
        tollPlaza36.setRate(new BigDecimal("28.00"));
        tollPlaza36.setState("Uttar Pradesh");
        
        TollPlaza tollPlaza37 = new TollPlaza("Manesar Toll Plaza", "Manesar, Haryana", "NH-8");
        tollPlaza37.setRate(new BigDecimal("55.00"));
        tollPlaza37.setState("Haryana");
        
        TollPlaza tollPlaza38 = new TollPlaza("KMP Expressway", "Kundli, Haryana", "KMP Expressway");
        tollPlaza38.setRate(new BigDecimal("105.00"));
        tollPlaza38.setState("Haryana");
        
        TollPlaza tollPlaza39 = new TollPlaza("Yamuna Expressway", "Greater Noida, Uttar Pradesh", "Yamuna Expressway");
        tollPlaza39.setRate(new BigDecimal("195.00"));
        tollPlaza39.setState("Uttar Pradesh");
        
        TollPlaza tollPlaza40 = new TollPlaza("Lucknow Toll Plaza", "Lucknow, Uttar Pradesh", "NH-27");
        tollPlaza40.setRate(new BigDecimal("85.00"));
        tollPlaza40.setState("Uttar Pradesh");
        
        TollPlaza tollPlaza41 = new TollPlaza("Agra Toll Plaza", "Agra, Uttar Pradesh", "NH-2");
        tollPlaza41.setRate(new BigDecimal("75.00"));
        tollPlaza41.setState("Uttar Pradesh");
        
        TollPlaza tollPlaza42 = new TollPlaza("Mathura Toll Plaza", "Mathura, Uttar Pradesh", "NH-2");
        tollPlaza42.setRate(new BigDecimal("65.00"));
        tollPlaza42.setState("Uttar Pradesh");
        
        TollPlaza tollPlaza43 = new TollPlaza("Hapur Toll Plaza", "Hapur, Uttar Pradesh", "NH-9");
        tollPlaza43.setRate(new BigDecimal("45.00"));
        tollPlaza43.setState("Uttar Pradesh");
        
        TollPlaza tollPlaza44 = new TollPlaza("Meerut Toll Plaza", "Meerut, Uttar Pradesh", "NH-58");
        tollPlaza44.setRate(new BigDecimal("50.00"));
        tollPlaza44.setState("Uttar Pradesh");
        
        TollPlaza tollPlaza45 = new TollPlaza("Saharanpur Toll Plaza", "Saharanpur, Uttar Pradesh", "NH-7");
        tollPlaza45.setRate(new BigDecimal("55.00"));
        tollPlaza45.setState("Uttar Pradesh");
        
        TollPlaza tollPlaza46 = new TollPlaza("Panipat Toll Plaza", "Panipat, Haryana", "NH-1");
        tollPlaza46.setRate(new BigDecimal("45.00"));
        tollPlaza46.setState("Haryana");
        
        TollPlaza tollPlaza47 = new TollPlaza("Karnal Toll Plaza", "Karnal, Haryana", "NH-1");
        tollPlaza47.setRate(new BigDecimal("50.00"));
        tollPlaza47.setState("Haryana");
        
        TollPlaza tollPlaza48 = new TollPlaza("Kurukshetra Toll Plaza", "Kurukshetra, Haryana", "NH-1");
        tollPlaza48.setRate(new BigDecimal("45.00"));
        tollPlaza48.setState("Haryana");
        
        TollPlaza tollPlaza49 = new TollPlaza("Ambala Toll Plaza", "Ambala, Haryana", "NH-1");
        tollPlaza49.setRate(new BigDecimal("55.00"));
        tollPlaza49.setState("Haryana");
        
        TollPlaza tollPlaza50 = new TollPlaza("Chandigarh Toll Plaza", "Chandigarh, Punjab", "NH-22");
        tollPlaza50.setRate(new BigDecimal("40.00"));
        tollPlaza50.setState("Punjab");
        
        TollPlaza tollPlaza51 = new TollPlaza("Ludhiana Toll Plaza", "Ludhiana, Punjab", "NH-95");
        tollPlaza51.setRate(new BigDecimal("60.00"));
        tollPlaza51.setState("Punjab");
        
        TollPlaza tollPlaza52 = new TollPlaza("Jalandhar Toll Plaza", "Jalandhar, Punjab", "NH-1");
        tollPlaza52.setRate(new BigDecimal("55.00"));
        tollPlaza52.setState("Punjab");
        
        TollPlaza tollPlaza53 = new TollPlaza("Amritsar Toll Plaza", "Amritsar, Punjab", "NH-1");
        tollPlaza53.setRate(new BigDecimal("65.00"));
        tollPlaza53.setState("Punjab");
 
        TollPlaza tollPlaza54 = new TollPlaza("Ahmedabad Toll Plaza", "Ahmedabad, Gujarat", "NH-8");
        tollPlaza54.setRate(new BigDecimal("70.00"));
        tollPlaza54.setState("Gujarat");
        
        TollPlaza tollPlaza55 = new TollPlaza("Vadodara Toll Plaza", "Vadodara, Gujarat", "NH-8");
        tollPlaza55.setRate(new BigDecimal("65.00"));
        tollPlaza55.setState("Gujarat");
        
        TollPlaza tollPlaza56 = new TollPlaza("Surat Toll Plaza", "Surat, Gujarat", "NH-8");
        tollPlaza56.setRate(new BigDecimal("75.00"));
        tollPlaza56.setState("Gujarat");
        
        TollPlaza tollPlaza57 = new TollPlaza("Rajkot Toll Plaza", "Rajkot, Gujarat", "NH-8A");
        tollPlaza57.setRate(new BigDecimal("60.00"));
        tollPlaza57.setState("Gujarat");
        
        TollPlaza tollPlaza58 = new TollPlaza("Jamnagar Toll Plaza", "Jamnagar, Gujarat", "NH-8A");
        tollPlaza58.setRate(new BigDecimal("55.00"));
        tollPlaza58.setState("Gujarat");
        
        TollPlaza tollPlaza59 = new TollPlaza("Bhavnagar Toll Plaza", "Bhavnagar, Gujarat", "NH-8A");
        tollPlaza59.setRate(new BigDecimal("50.00"));
        tollPlaza59.setState("Gujarat");
        
        TollPlaza tollPlaza60 = new TollPlaza("Anand Toll Plaza", "Anand, Gujarat", "NH-8");
        tollPlaza60.setRate(new BigDecimal("45.00"));
        tollPlaza60.setState("Gujarat");
        
        TollPlaza tollPlaza61 = new TollPlaza("Gandhinagar Toll Plaza", "Gandhinagar, Gujarat", "NH-8");
        tollPlaza61.setRate(new BigDecimal("40.00"));
        tollPlaza61.setState("Gujarat");
        
        TollPlaza tollPlaza62 = new TollPlaza("Mehsana Toll Plaza", "Mehsana, Gujarat", "NH-8");
        tollPlaza62.setRate(new BigDecimal("45.00"));
        tollPlaza62.setState("Gujarat");
        
        TollPlaza tollPlaza63 = new TollPlaza("Palanpur Toll Plaza", "Palanpur, Gujarat", "NH-8");
        tollPlaza63.setRate(new BigDecimal("50.00"));
        tollPlaza63.setState("Gujarat");
        
        TollPlaza tollPlaza64 = new TollPlaza("Vapi Toll Plaza", "Vapi, Gujarat", "NH-8");
        tollPlaza64.setRate(new BigDecimal("55.00"));
        tollPlaza64.setState("Gujarat");
        
        TollPlaza tollPlaza65 = new TollPlaza("Navsari Toll Plaza", "Navsari, Gujarat", "NH-8");
        tollPlaza65.setRate(new BigDecimal("45.00"));
        tollPlaza65.setState("Gujarat");
        
        TollPlaza tollPlaza66 = new TollPlaza("Bharuch Toll Plaza", "Bharuch, Gujarat", "NH-8");
        tollPlaza66.setRate(new BigDecimal("50.00"));
        tollPlaza66.setState("Gujarat");
        
        TollPlaza tollPlaza67 = new TollPlaza("Ankleshwar Toll Plaza", "Ankleshwar, Gujarat", "NH-8");
        tollPlaza67.setRate(new BigDecimal("45.00"));
        tollPlaza67.setState("Gujarat");

        TollPlaza tollPlaza68 = new TollPlaza("Jaipur Toll Plaza", "Jaipur, Rajasthan", "NH-8");
        tollPlaza68.setRate(new BigDecimal("85.00"));
        tollPlaza68.setState("Rajasthan");
        
        TollPlaza tollPlaza69 = new TollPlaza("Jodhpur Toll Plaza", "Jodhpur, Rajasthan", "NH-114");
        tollPlaza69.setRate(new BigDecimal("80.00"));
        tollPlaza69.setState("Rajasthan");
        
        TollPlaza tollPlaza70 = new TollPlaza("Udaipur Toll Plaza", "Udaipur, Rajasthan", "NH-8");
        tollPlaza70.setRate(new BigDecimal("75.00"));
        tollPlaza70.setState("Rajasthan");
        
        TollPlaza tollPlaza71 = new TollPlaza("Ajmer Toll Plaza", "Ajmer, Rajasthan", "NH-8");
        tollPlaza71.setRate(new BigDecimal("70.00"));
        tollPlaza71.setState("Rajasthan");
        
        TollPlaza tollPlaza72 = new TollPlaza("Kota Toll Plaza", "Kota, Rajasthan", "NH-76");
        tollPlaza72.setRate(new BigDecimal("65.00"));
        tollPlaza72.setState("Rajasthan");
        
        TollPlaza tollPlaza73 = new TollPlaza("Bikaner Toll Plaza", "Bikaner, Rajasthan", "NH-15");
        tollPlaza73.setRate(new BigDecimal("75.00"));
        tollPlaza73.setState("Rajasthan");
        
        TollPlaza tollPlaza74 = new TollPlaza("Alwar Toll Plaza", "Alwar, Rajasthan", "NH-248A");
        tollPlaza74.setRate(new BigDecimal("60.00"));
        tollPlaza74.setState("Rajasthan");
        
        TollPlaza tollPlaza75 = new TollPlaza("Bharatpur Toll Plaza", "Bharatpur, Rajasthan", "NH-2");
        tollPlaza75.setRate(new BigDecimal("55.00"));
        tollPlaza75.setState("Rajasthan");
        
        TollPlaza tollPlaza76 = new TollPlaza("Sikar Toll Plaza", "Sikar, Rajasthan", "NH-52");
        tollPlaza76.setRate(new BigDecimal("50.00"));
        tollPlaza76.setState("Rajasthan");
        
        TollPlaza tollPlaza77 = new TollPlaza("Bhilwara Toll Plaza", "Bhilwara, Rajasthan", "NH-79");
        tollPlaza77.setRate(new BigDecimal("55.00"));
        tollPlaza77.setState("Rajasthan");

        TollPlaza tollPlaza78 = new TollPlaza("Bhopal Toll Plaza", "Bhopal, Madhya Pradesh", "NH-46");
        tollPlaza78.setRate(new BigDecimal("70.00"));
        tollPlaza78.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza79 = new TollPlaza("Indore Toll Plaza", "Indore, Madhya Pradesh", "NH-3");
        tollPlaza79.setRate(new BigDecimal("75.00"));
        tollPlaza79.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza80 = new TollPlaza("Jabalpur Toll Plaza", "Jabalpur, Madhya Pradesh", "NH-7");
        tollPlaza80.setRate(new BigDecimal("65.00"));
        tollPlaza80.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza81 = new TollPlaza("Gwalior Toll Plaza", "Gwalior, Madhya Pradesh", "NH-75");
        tollPlaza81.setRate(new BigDecimal("60.00"));
        tollPlaza81.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza82 = new TollPlaza("Ujjain Toll Plaza", "Ujjain, Madhya Pradesh", "NH-52");
        tollPlaza82.setRate(new BigDecimal("55.00"));
        tollPlaza82.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza83 = new TollPlaza("Sagar Toll Plaza", "Sagar, Madhya Pradesh", "NH-26");
        tollPlaza83.setRate(new BigDecimal("50.00"));
        tollPlaza83.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza84 = new TollPlaza("Dewas Toll Plaza", "Dewas, Madhya Pradesh", "NH-3");
        tollPlaza84.setRate(new BigDecimal("45.00"));
        tollPlaza84.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza85 = new TollPlaza("Ratlam Toll Plaza", "Ratlam, Madhya Pradesh", "NH-79");
        tollPlaza85.setRate(new BigDecimal("50.00"));
        tollPlaza85.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza86 = new TollPlaza("Satna Toll Plaza", "Satna, Madhya Pradesh", "NH-7");
        tollPlaza86.setRate(new BigDecimal("55.00"));
        tollPlaza86.setState("Madhya Pradesh");
        
        TollPlaza tollPlaza87 = new TollPlaza("Rewa Toll Plaza", "Rewa, Madhya Pradesh", "NH-7");
        tollPlaza87.setRate(new BigDecimal("50.00"));
        tollPlaza87.setState("Madhya Pradesh");

        TollPlaza tollPlaza88 = new TollPlaza("Bangalore Toll Plaza", "Bangalore, Karnataka", "NH-4");
        tollPlaza88.setRate(new BigDecimal("90.00"));
        tollPlaza88.setState("Karnataka");
        
        TollPlaza tollPlaza89 = new TollPlaza("Mysore Toll Plaza", "Mysore, Karnataka", "NH-212");
        tollPlaza89.setRate(new BigDecimal("70.00"));
        tollPlaza89.setState("Karnataka");
        
        TollPlaza tollPlaza90 = new TollPlaza("Mangalore Toll Plaza", "Mangalore, Karnataka", "NH-66");
        tollPlaza90.setRate(new BigDecimal("65.00"));
        tollPlaza90.setState("Karnataka");
        
        TollPlaza tollPlaza91 = new TollPlaza("Hubli Toll Plaza", "Hubli, Karnataka", "NH-63");
        tollPlaza91.setRate(new BigDecimal("60.00"));
        tollPlaza91.setState("Karnataka");
        
        TollPlaza tollPlaza92 = new TollPlaza("Belgaum Toll Plaza", "Belgaum, Karnataka", "NH-4");
        tollPlaza92.setRate(new BigDecimal("55.00"));
        tollPlaza92.setState("Karnataka");
        
        TollPlaza tollPlaza93 = new TollPlaza("Tumkur Toll Plaza", "Tumkur, Karnataka", "NH-4");
        tollPlaza93.setRate(new BigDecimal("50.00"));
        tollPlaza93.setState("Karnataka");
        
        TollPlaza tollPlaza94 = new TollPlaza("Bellary Toll Plaza", "Bellary, Karnataka", "NH-50");
        tollPlaza94.setRate(new BigDecimal("55.00"));
        tollPlaza94.setState("Karnataka");
        
        TollPlaza tollPlaza95 = new TollPlaza("Chitradurga Toll Plaza", "Chitradurga, Karnataka", "NH-4");
        tollPlaza95.setRate(new BigDecimal("50.00"));
        tollPlaza95.setState("Karnataka");
        
        TollPlaza tollPlaza96 = new TollPlaza("Hassan Toll Plaza", "Hassan, Karnataka", "NH-75");
        tollPlaza96.setRate(new BigDecimal("45.00"));
        tollPlaza96.setState("Karnataka");
        
        TollPlaza tollPlaza97 = new TollPlaza("Davangere Toll Plaza", "Davangere, Karnataka", "NH-4");
        tollPlaza97.setRate(new BigDecimal("50.00"));
        tollPlaza97.setState("Karnataka");

        TollPlaza tollPlaza98 = new TollPlaza("Chennai Toll Plaza", "Chennai, Tamil Nadu", "NH-5");
        tollPlaza98.setRate(new BigDecimal("95.00"));
        tollPlaza98.setState("Tamil Nadu");
        
        TollPlaza tollPlaza99 = new TollPlaza("Coimbatore Toll Plaza", "Coimbatore, Tamil Nadu", "NH-81");
        tollPlaza99.setRate(new BigDecimal("80.00"));
        tollPlaza99.setState("Tamil Nadu");
        
        TollPlaza tollPlaza100 = new TollPlaza("Madurai Toll Plaza", "Madurai, Tamil Nadu", "NH-7");
        tollPlaza100.setRate(new BigDecimal("75.00"));
        tollPlaza100.setState("Tamil Nadu");
        
        TollPlaza tollPlaza101 = new TollPlaza("Salem Toll Plaza", "Salem, Tamil Nadu", "NH-68");
        tollPlaza101.setRate(new BigDecimal("70.00"));
        tollPlaza101.setState("Tamil Nadu");
        
        TollPlaza tollPlaza102 = new TollPlaza("Tiruchirapalli Toll Plaza", "Tiruchirapalli, Tamil Nadu", "NH-83");
        tollPlaza102.setRate(new BigDecimal("65.00"));
        tollPlaza102.setState("Tamil Nadu");
        
        TollPlaza tollPlaza103 = new TollPlaza("Vellore Toll Plaza", "Vellore, Tamil Nadu", "NH-46");
        tollPlaza103.setRate(new BigDecimal("60.00"));
        tollPlaza103.setState("Tamil Nadu");
        
        TollPlaza tollPlaza104 = new TollPlaza("Tirunelveli Toll Plaza", "Tirunelveli, Tamil Nadu", "NH-44");
        tollPlaza104.setRate(new BigDecimal("70.00"));
        tollPlaza104.setState("Tamil Nadu");
        
        TollPlaza tollPlaza105 = new TollPlaza("Erode Toll Plaza", "Erode, Tamil Nadu", "NH-44");
        tollPlaza105.setRate(new BigDecimal("55.00"));
        tollPlaza105.setState("Tamil Nadu");
        
        TollPlaza tollPlaza106 = new TollPlaza("Thanjavur Toll Plaza", "Thanjavur, Tamil Nadu", "NH-83");
        tollPlaza106.setRate(new BigDecimal("50.00"));
        tollPlaza106.setState("Tamil Nadu");
        
        TollPlaza tollPlaza107 = new TollPlaza("Kanchipuram Toll Plaza", "Kanchipuram, Tamil Nadu", "NH-4");
        tollPlaza107.setRate(new BigDecimal("55.00"));
        tollPlaza107.setState("Tamil Nadu");

        TollPlaza tollPlaza108 = new TollPlaza("Hyderabad Toll Plaza", "Hyderabad, Telangana", "NH-44");
        tollPlaza108.setRate(new BigDecimal("85.00"));
        tollPlaza108.setState("Telangana");
        
        TollPlaza tollPlaza109 = new TollPlaza("Vijayawada Toll Plaza", "Vijayawada, Andhra Pradesh", "NH-65");
        tollPlaza109.setRate(new BigDecimal("75.00"));
        tollPlaza109.setState("Andhra Pradesh");
        
        TollPlaza tollPlaza110 = new TollPlaza("Visakhapatnam Toll Plaza", "Visakhapatnam, Andhra Pradesh", "NH-16");
        tollPlaza110.setRate(new BigDecimal("80.00"));
        tollPlaza110.setState("Andhra Pradesh");
        
        TollPlaza tollPlaza111 = new TollPlaza("Tirupati Toll Plaza", "Tirupati, Andhra Pradesh", "NH-40");
        tollPlaza111.setRate(new BigDecimal("70.00"));
        tollPlaza111.setState("Andhra Pradesh");
        
        TollPlaza tollPlaza112 = new TollPlaza("Guntur Toll Plaza", "Guntur, Andhra Pradesh", "NH-5");
        tollPlaza112.setRate(new BigDecimal("65.00"));
        tollPlaza112.setState("Andhra Pradesh");
        
        TollPlaza tollPlaza113 = new TollPlaza("Warangal Toll Plaza", "Warangal, Telangana", "NH-163");
        tollPlaza113.setRate(new BigDecimal("60.00"));
        tollPlaza113.setState("Telangana");
        
        TollPlaza tollPlaza114 = new TollPlaza("Nellore Toll Plaza", "Nellore, Andhra Pradesh", "NH-5");
        tollPlaza114.setRate(new BigDecimal("65.00"));
        tollPlaza114.setState("Andhra Pradesh");
        
        TollPlaza tollPlaza115 = new TollPlaza("Kurnool Toll Plaza", "Kurnool, Andhra Pradesh", "NH-40");
        tollPlaza115.setRate(new BigDecimal("60.00"));
        tollPlaza115.setState("Andhra Pradesh");
        
        TollPlaza tollPlaza116 = new TollPlaza("Kadapa Toll Plaza", "Kadapa, Andhra Pradesh", "NH-40");
        tollPlaza116.setRate(new BigDecimal("55.00"));
        tollPlaza116.setState("Andhra Pradesh");
        
        TollPlaza tollPlaza117 = new TollPlaza("Anantapur Toll Plaza", "Anantapur, Andhra Pradesh", "NH-44");
        tollPlaza117.setRate(new BigDecimal("60.00"));
        tollPlaza117.setState("Andhra Pradesh");

        TollPlaza tollPlaza118 = new TollPlaza("Kochi Toll Plaza", "Kochi, Kerala", "NH-47");
        tollPlaza118.setRate(new BigDecimal("75.00"));
        tollPlaza118.setState("Kerala");
        
        TollPlaza tollPlaza119 = new TollPlaza("Thiruvananthapuram Toll Plaza", "Thiruvananthapuram, Kerala", "NH-47");
        tollPlaza119.setRate(new BigDecimal("70.00"));
        tollPlaza119.setState("Kerala");
        
        TollPlaza tollPlaza120 = new TollPlaza("Kozhikode Toll Plaza", "Kozhikode, Kerala", "NH-17");
        tollPlaza120.setRate(new BigDecimal("65.00"));
        tollPlaza120.setState("Kerala");
        
        TollPlaza tollPlaza121 = new TollPlaza("Thrissur Toll Plaza", "Thrissur, Kerala", "NH-47");
        tollPlaza121.setRate(new BigDecimal("60.00"));
        tollPlaza121.setState("Kerala");
        
        TollPlaza tollPlaza122 = new TollPlaza("Kollam Toll Plaza", "Kollam, Kerala", "NH-47");
        tollPlaza122.setRate(new BigDecimal("55.00"));
        tollPlaza122.setState("Kerala");
        
        TollPlaza tollPlaza123 = new TollPlaza("Palakkad Toll Plaza", "Palakkad, Kerala", "NH-544");
        tollPlaza123.setRate(new BigDecimal("60.00"));
        tollPlaza123.setState("Kerala");
        
        TollPlaza tollPlaza124 = new TollPlaza("Kannur Toll Plaza", "Kannur, Kerala", "NH-17");
        tollPlaza124.setRate(new BigDecimal("65.00"));
        tollPlaza124.setState("Kerala");
        
        TollPlaza tollPlaza125 = new TollPlaza("Alappuzha Toll Plaza", "Alappuzha, Kerala", "NH-47");
        tollPlaza125.setRate(new BigDecimal("50.00"));
        tollPlaza125.setState("Kerala");
        
        TollPlaza tollPlaza126 = new TollPlaza("Kottayam Toll Plaza", "Kottayam, Kerala", "NH-183");
        tollPlaza126.setRate(new BigDecimal("55.00"));
        tollPlaza126.setState("Kerala");
        
        TollPlaza tollPlaza127 = new TollPlaza("Malappuram Toll Plaza", "Malappuram, Kerala", "NH-17");
        tollPlaza127.setRate(new BigDecimal("50.00"));
        tollPlaza127.setState("Kerala");

        TollPlaza tollPlaza128 = new TollPlaza("Kolkata Toll Plaza", "Kolkata, West Bengal", "NH-2");
        tollPlaza128.setRate(new BigDecimal("45.00"));
        tollPlaza128.setState("West Bengal");
        
        TollPlaza tollPlaza129 = new TollPlaza("Durgapur Toll Plaza", "Durgapur, West Bengal", "NH-14");
        tollPlaza129.setRate(new BigDecimal("55.00"));
        tollPlaza129.setState("West Bengal");
        
        TollPlaza tollPlaza130 = new TollPlaza("Asansol Toll Plaza", "Asansol, West Bengal", "NH-2");
        tollPlaza130.setRate(new BigDecimal("50.00"));
        tollPlaza130.setState("West Bengal");
        
        TollPlaza tollPlaza131 = new TollPlaza("Siliguri Toll Plaza", "Siliguri, West Bengal", "NH-31");
        tollPlaza131.setRate(new BigDecimal("60.00"));
        tollPlaza131.setState("West Bengal");
        
        TollPlaza tollPlaza132 = new TollPlaza("Howrah Toll Plaza", "Howrah, West Bengal", "NH-6");
        tollPlaza132.setRate(new BigDecimal("40.00"));
        tollPlaza132.setState("West Bengal");
        
        TollPlaza tollPlaza133 = new TollPlaza("Burdwan Toll Plaza", "Burdwan, West Bengal", "NH-2");
        tollPlaza133.setRate(new BigDecimal("45.00"));
        tollPlaza133.setState("West Bengal");
        
        TollPlaza tollPlaza134 = new TollPlaza("Malda Toll Plaza", "Malda, West Bengal", "NH-34");
        tollPlaza134.setRate(new BigDecimal("50.00"));
        tollPlaza134.setState("West Bengal");
        
        TollPlaza tollPlaza135 = new TollPlaza("Krishnanagar Toll Plaza", "Krishnanagar, West Bengal", "NH-34");
        tollPlaza135.setRate(new BigDecimal("45.00"));
        tollPlaza135.setState("West Bengal");

        TollPlaza tollPlaza136 = new TollPlaza("Bhubaneswar Toll Plaza", "Bhubaneswar, Odisha", "NH-16");
        tollPlaza136.setRate(new BigDecimal("70.00"));
        tollPlaza136.setState("Odisha");
        
        TollPlaza tollPlaza137 = new TollPlaza("Cuttack Toll Plaza", "Cuttack, Odisha", "NH-16");
        tollPlaza137.setRate(new BigDecimal("65.00"));
        tollPlaza137.setState("Odisha");
        
        TollPlaza tollPlaza138 = new TollPlaza("Puri Toll Plaza", "Puri, Odisha", "NH-203");
        tollPlaza138.setRate(new BigDecimal("60.00"));
        tollPlaza138.setState("Odisha");
        
        TollPlaza tollPlaza139 = new TollPlaza("Berhampur Toll Plaza", "Berhampur, Odisha", "NH-16");
        tollPlaza139.setRate(new BigDecimal("55.00"));
        tollPlaza139.setState("Odisha");
        
        TollPlaza tollPlaza140 = new TollPlaza("Rourkela Toll Plaza", "Rourkela, Odisha", "NH-143");
        tollPlaza140.setRate(new BigDecimal("60.00"));
        tollPlaza140.setState("Odisha");
        
        TollPlaza tollPlaza141 = new TollPlaza("Sambalpur Toll Plaza", "Sambalpur, Odisha", "NH-6");
        tollPlaza141.setRate(new BigDecimal("55.00"));
        tollPlaza141.setState("Odisha");

        TollPlaza tollPlaza142 = new TollPlaza("Patna Toll Plaza", "Patna, Bihar", "NH-31");
        tollPlaza142.setRate(new BigDecimal("65.00"));
        tollPlaza142.setState("Bihar");
        
        TollPlaza tollPlaza143 = new TollPlaza("Gaya Toll Plaza", "Gaya, Bihar", "NH-83");
        tollPlaza143.setRate(new BigDecimal("55.00"));
        tollPlaza143.setState("Bihar");
        
        TollPlaza tollPlaza144 = new TollPlaza("Muzaffarpur Toll Plaza", "Muzaffarpur, Bihar", "NH-28");
        tollPlaza144.setRate(new BigDecimal("50.00"));
        tollPlaza144.setState("Bihar");
        
        TollPlaza tollPlaza145 = new TollPlaza("Bhagalpur Toll Plaza", "Bhagalpur, Bihar", "NH-80");
        tollPlaza145.setRate(new BigDecimal("55.00"));
        tollPlaza145.setState("Bihar");
        
        TollPlaza tollPlaza146 = new TollPlaza("Ranchi Toll Plaza", "Ranchi, Jharkhand", "NH-33");
        tollPlaza146.setRate(new BigDecimal("70.00"));
        tollPlaza146.setState("Jharkhand");
        
        TollPlaza tollPlaza147 = new TollPlaza("Jamshedpur Toll Plaza", "Jamshedpur, Jharkhand", "NH-33");
        tollPlaza147.setRate(new BigDecimal("65.00"));
        tollPlaza147.setState("Jharkhand");
        
        TollPlaza tollPlaza148 = new TollPlaza("Dhanbad Toll Plaza", "Dhanbad, Jharkhand", "NH-32");
        tollPlaza148.setRate(new BigDecimal("60.00"));
        tollPlaza148.setState("Jharkhand");
        
        TollPlaza tollPlaza149 = new TollPlaza("Bokaro Toll Plaza", "Bokaro, Jharkhand", "NH-18");
        tollPlaza149.setRate(new BigDecimal("55.00"));
        tollPlaza149.setState("Jharkhand");

        TollPlaza tollPlaza150 = new TollPlaza("Guwahati Toll Plaza", "Guwahati, Assam", "NH-37");
        tollPlaza150.setRate(new BigDecimal("75.00"));
        tollPlaza150.setState("Assam");
        
        TollPlaza tollPlaza151 = new TollPlaza("Dibrugarh Toll Plaza", "Dibrugarh, Assam", "NH-37");
        tollPlaza151.setRate(new BigDecimal("70.00"));
        tollPlaza151.setState("Assam");
        
        TollPlaza tollPlaza152 = new TollPlaza("Silchar Toll Plaza", "Silchar, Assam", "NH-44");
        tollPlaza152.setRate(new BigDecimal("65.00"));
        tollPlaza152.setState("Assam");
        
        TollPlaza tollPlaza153 = new TollPlaza("Jorhat Toll Plaza", "Jorhat, Assam", "NH-37");
        tollPlaza153.setRate(new BigDecimal("60.00"));
        tollPlaza153.setState("Assam");
        
        TollPlaza tollPlaza154 = new TollPlaza("Tezpur Toll Plaza", "Tezpur, Assam", "NH-15");
        tollPlaza154.setRate(new BigDecimal("55.00"));
        tollPlaza154.setState("Assam");
        
        TollPlaza tollPlaza155 = new TollPlaza("Nagaon Toll Plaza", "Nagaon, Assam", "NH-37");
        tollPlaza155.setRate(new BigDecimal("50.00"));
        tollPlaza155.setState("Assam");

        TollPlaza tollPlaza156 = new TollPlaza("Shimla Toll Plaza", "Shimla, Himachal Pradesh", "NH-5");
        tollPlaza156.setRate(new BigDecimal("85.00"));
        tollPlaza156.setState("Himachal Pradesh");
        
        TollPlaza tollPlaza157 = new TollPlaza("Manali Toll Plaza", "Manali, Himachal Pradesh", "NH-21");
        tollPlaza157.setRate(new BigDecimal("90.00"));
        tollPlaza157.setState("Himachal Pradesh");
        
        TollPlaza tollPlaza158 = new TollPlaza("Dharamshala Toll Plaza", "Dharamshala, Himachal Pradesh", "NH-154");
        tollPlaza158.setRate(new BigDecimal("80.00"));
        tollPlaza158.setState("Himachal Pradesh");
        
        TollPlaza tollPlaza159 = new TollPlaza("Dehradun Toll Plaza", "Dehradun, Uttarakhand", "NH-7");
        tollPlaza159.setRate(new BigDecimal("75.00"));
        tollPlaza159.setState("Uttarakhand");
        
        TollPlaza tollPlaza160 = new TollPlaza("Haridwar Toll Plaza", "Haridwar, Uttarakhand", "NH-58");
        tollPlaza160.setRate(new BigDecimal("70.00"));
        tollPlaza160.setState("Uttarakhand");
        
        TollPlaza tollPlaza161 = new TollPlaza("Rishikesh Toll Plaza", "Rishikesh, Uttarakhand", "NH-58");
        tollPlaza161.setRate(new BigDecimal("65.00"));
        tollPlaza161.setState("Uttarakhand");
        
        TollPlaza tollPlaza162 = new TollPlaza("Roorkee Toll Plaza", "Roorkee, Uttarakhand", "NH-58");
        tollPlaza162.setRate(new BigDecimal("60.00"));
        tollPlaza162.setState("Uttarakhand");
        
        TollPlaza tollPlaza163 = new TollPlaza("Nainital Toll Plaza", "Nainital, Uttarakhand", "NH-87");
        tollPlaza163.setRate(new BigDecimal("80.00"));
        tollPlaza163.setState("Uttarakhand");

        TollPlaza tollPlaza164 = new TollPlaza("Jammu Toll Plaza", "Jammu, Jammu & Kashmir", "NH-44");
        tollPlaza164.setRate(new BigDecimal("95.00"));
        tollPlaza164.setState("Jammu & Kashmir");
        
        TollPlaza tollPlaza165 = new TollPlaza("Srinagar Toll Plaza", "Srinagar, Jammu & Kashmir", "NH-44");
        tollPlaza165.setRate(new BigDecimal("100.00"));
        tollPlaza165.setState("Jammu & Kashmir");
        
        TollPlaza tollPlaza166 = new TollPlaza("Udhampur Toll Plaza", "Udhampur, Jammu & Kashmir", "NH-44");
        tollPlaza166.setRate(new BigDecimal("85.00"));
        tollPlaza166.setState("Jammu & Kashmir");
        
        TollPlaza tollPlaza167 = new TollPlaza("Kathua Toll Plaza", "Kathua, Jammu & Kashmir", "NH-44");
        tollPlaza167.setRate(new BigDecimal("80.00"));
        tollPlaza167.setState("Jammu & Kashmir");

        tollPlaza1 = tollPlazaRepository.save(tollPlaza1);
        tollPlaza2 = tollPlazaRepository.save(tollPlaza2);
        tollPlaza3 = tollPlazaRepository.save(tollPlaza3);
        tollPlaza4 = tollPlazaRepository.save(tollPlaza4);
        tollPlaza5 = tollPlazaRepository.save(tollPlaza5);
        tollPlaza6 = tollPlazaRepository.save(tollPlaza6);
        tollPlaza7 = tollPlazaRepository.save(tollPlaza7);
        tollPlaza8 = tollPlazaRepository.save(tollPlaza8);
        tollPlaza9 = tollPlazaRepository.save(tollPlaza9);
        tollPlaza10 = tollPlazaRepository.save(tollPlaza10);
        tollPlaza11 = tollPlazaRepository.save(tollPlaza11);
        tollPlaza12 = tollPlazaRepository.save(tollPlaza12);
        tollPlaza13 = tollPlazaRepository.save(tollPlaza13);
        tollPlaza14 = tollPlazaRepository.save(tollPlaza14);
        tollPlaza15 = tollPlazaRepository.save(tollPlaza15);
        tollPlaza16 = tollPlazaRepository.save(tollPlaza16);
        tollPlaza17 = tollPlazaRepository.save(tollPlaza17);
        tollPlaza18 = tollPlazaRepository.save(tollPlaza18);
        tollPlaza19 = tollPlazaRepository.save(tollPlaza19);
        tollPlaza20 = tollPlazaRepository.save(tollPlaza20);
        tollPlaza21 = tollPlazaRepository.save(tollPlaza21);
        tollPlaza22 = tollPlazaRepository.save(tollPlaza22);
        tollPlaza23 = tollPlazaRepository.save(tollPlaza23);
        tollPlaza24 = tollPlazaRepository.save(tollPlaza24);
        tollPlaza25 = tollPlazaRepository.save(tollPlaza25);

        tollPlaza26 = tollPlazaRepository.save(tollPlaza26);
        tollPlaza27 = tollPlazaRepository.save(tollPlaza27);
        tollPlaza28 = tollPlazaRepository.save(tollPlaza28);
        tollPlaza29 = tollPlazaRepository.save(tollPlaza29);
        tollPlaza30 = tollPlazaRepository.save(tollPlaza30);
        tollPlaza31 = tollPlazaRepository.save(tollPlaza31);
        tollPlaza32 = tollPlazaRepository.save(tollPlaza32);
        tollPlaza33 = tollPlazaRepository.save(tollPlaza33);
        tollPlaza34 = tollPlazaRepository.save(tollPlaza34);
        tollPlaza35 = tollPlazaRepository.save(tollPlaza35);

        tollPlaza36 = tollPlazaRepository.save(tollPlaza36);
        tollPlaza37 = tollPlazaRepository.save(tollPlaza37);
        tollPlaza38 = tollPlazaRepository.save(tollPlaza38);
        tollPlaza39 = tollPlazaRepository.save(tollPlaza39);
        tollPlaza40 = tollPlazaRepository.save(tollPlaza40);
        tollPlaza41 = tollPlazaRepository.save(tollPlaza41);
        tollPlaza42 = tollPlazaRepository.save(tollPlaza42);
        tollPlaza43 = tollPlazaRepository.save(tollPlaza43);
        tollPlaza44 = tollPlazaRepository.save(tollPlaza44);
        tollPlaza45 = tollPlazaRepository.save(tollPlaza45);
        tollPlaza46 = tollPlazaRepository.save(tollPlaza46);
        tollPlaza47 = tollPlazaRepository.save(tollPlaza47);
        tollPlaza48 = tollPlazaRepository.save(tollPlaza48);
        tollPlaza49 = tollPlazaRepository.save(tollPlaza49);
        tollPlaza50 = tollPlazaRepository.save(tollPlaza50);
        tollPlaza51 = tollPlazaRepository.save(tollPlaza51);
        tollPlaza52 = tollPlazaRepository.save(tollPlaza52);
        tollPlaza53 = tollPlazaRepository.save(tollPlaza53);

        tollPlaza54 = tollPlazaRepository.save(tollPlaza54);
        tollPlaza55 = tollPlazaRepository.save(tollPlaza55);
        tollPlaza56 = tollPlazaRepository.save(tollPlaza56);
        tollPlaza57 = tollPlazaRepository.save(tollPlaza57);
        tollPlaza58 = tollPlazaRepository.save(tollPlaza58);
        tollPlaza59 = tollPlazaRepository.save(tollPlaza59);
        tollPlaza60 = tollPlazaRepository.save(tollPlaza60);
        tollPlaza61 = tollPlazaRepository.save(tollPlaza61);
        tollPlaza62 = tollPlazaRepository.save(tollPlaza62);
        tollPlaza63 = tollPlazaRepository.save(tollPlaza63);
        tollPlaza64 = tollPlazaRepository.save(tollPlaza64);
        tollPlaza65 = tollPlazaRepository.save(tollPlaza65);
        tollPlaza66 = tollPlazaRepository.save(tollPlaza66);
        tollPlaza67 = tollPlazaRepository.save(tollPlaza67);

        tollPlaza68 = tollPlazaRepository.save(tollPlaza68);
        tollPlaza69 = tollPlazaRepository.save(tollPlaza69);
        tollPlaza70 = tollPlazaRepository.save(tollPlaza70);
        tollPlaza71 = tollPlazaRepository.save(tollPlaza71);
        tollPlaza72 = tollPlazaRepository.save(tollPlaza72);
        tollPlaza73 = tollPlazaRepository.save(tollPlaza73);
        tollPlaza74 = tollPlazaRepository.save(tollPlaza74);
        tollPlaza75 = tollPlazaRepository.save(tollPlaza75);
        tollPlaza76 = tollPlazaRepository.save(tollPlaza76);
        tollPlaza77 = tollPlazaRepository.save(tollPlaza77);

        tollPlaza78 = tollPlazaRepository.save(tollPlaza78);
        tollPlaza79 = tollPlazaRepository.save(tollPlaza79);
        tollPlaza80 = tollPlazaRepository.save(tollPlaza80);
        tollPlaza81 = tollPlazaRepository.save(tollPlaza81);
        tollPlaza82 = tollPlazaRepository.save(tollPlaza82);
        tollPlaza83 = tollPlazaRepository.save(tollPlaza83);
        tollPlaza84 = tollPlazaRepository.save(tollPlaza84);
        tollPlaza85 = tollPlazaRepository.save(tollPlaza85);
        tollPlaza86 = tollPlazaRepository.save(tollPlaza86);
        tollPlaza87 = tollPlazaRepository.save(tollPlaza87);

        tollPlaza88 = tollPlazaRepository.save(tollPlaza88);
        tollPlaza89 = tollPlazaRepository.save(tollPlaza89);
        tollPlaza90 = tollPlazaRepository.save(tollPlaza90);
        tollPlaza91 = tollPlazaRepository.save(tollPlaza91);
        tollPlaza92 = tollPlazaRepository.save(tollPlaza92);
        tollPlaza93 = tollPlazaRepository.save(tollPlaza93);
        tollPlaza94 = tollPlazaRepository.save(tollPlaza94);
        tollPlaza95 = tollPlazaRepository.save(tollPlaza95);
        tollPlaza96 = tollPlazaRepository.save(tollPlaza96);
        tollPlaza97 = tollPlazaRepository.save(tollPlaza97);

        tollPlaza98 = tollPlazaRepository.save(tollPlaza98);
        tollPlaza99 = tollPlazaRepository.save(tollPlaza99);
        tollPlaza100 = tollPlazaRepository.save(tollPlaza100);
        tollPlaza101 = tollPlazaRepository.save(tollPlaza101);
        tollPlaza102 = tollPlazaRepository.save(tollPlaza102);
        tollPlaza103 = tollPlazaRepository.save(tollPlaza103);
        tollPlaza104 = tollPlazaRepository.save(tollPlaza104);
        tollPlaza105 = tollPlazaRepository.save(tollPlaza105);
        tollPlaza106 = tollPlazaRepository.save(tollPlaza106);
        tollPlaza107 = tollPlazaRepository.save(tollPlaza107);

        tollPlaza108 = tollPlazaRepository.save(tollPlaza108);
        tollPlaza109 = tollPlazaRepository.save(tollPlaza109);
        tollPlaza110 = tollPlazaRepository.save(tollPlaza110);
        tollPlaza111 = tollPlazaRepository.save(tollPlaza111);
        tollPlaza112 = tollPlazaRepository.save(tollPlaza112);
        tollPlaza113 = tollPlazaRepository.save(tollPlaza113);
        tollPlaza114 = tollPlazaRepository.save(tollPlaza114);
        tollPlaza115 = tollPlazaRepository.save(tollPlaza115);
        tollPlaza116 = tollPlazaRepository.save(tollPlaza116);
        tollPlaza117 = tollPlazaRepository.save(tollPlaza117);

        tollPlaza118 = tollPlazaRepository.save(tollPlaza118);
        tollPlaza119 = tollPlazaRepository.save(tollPlaza119);
        tollPlaza120 = tollPlazaRepository.save(tollPlaza120);
        tollPlaza121 = tollPlazaRepository.save(tollPlaza121);
        tollPlaza122 = tollPlazaRepository.save(tollPlaza122);
        tollPlaza123 = tollPlazaRepository.save(tollPlaza123);
        tollPlaza124 = tollPlazaRepository.save(tollPlaza124);
        tollPlaza125 = tollPlazaRepository.save(tollPlaza125);
        tollPlaza126 = tollPlazaRepository.save(tollPlaza126);
        tollPlaza127 = tollPlazaRepository.save(tollPlaza127);

        tollPlaza128 = tollPlazaRepository.save(tollPlaza128);
        tollPlaza129 = tollPlazaRepository.save(tollPlaza129);
        tollPlaza130 = tollPlazaRepository.save(tollPlaza130);
        tollPlaza131 = tollPlazaRepository.save(tollPlaza131);
        tollPlaza132 = tollPlazaRepository.save(tollPlaza132);
        tollPlaza133 = tollPlazaRepository.save(tollPlaza133);
        tollPlaza134 = tollPlazaRepository.save(tollPlaza134);
        tollPlaza135 = tollPlazaRepository.save(tollPlaza135);

        tollPlaza136 = tollPlazaRepository.save(tollPlaza136);
        tollPlaza137 = tollPlazaRepository.save(tollPlaza137);
        tollPlaza138 = tollPlazaRepository.save(tollPlaza138);
        tollPlaza139 = tollPlazaRepository.save(tollPlaza139);
        tollPlaza140 = tollPlazaRepository.save(tollPlaza140);
        tollPlaza141 = tollPlazaRepository.save(tollPlaza141);

        tollPlaza142 = tollPlazaRepository.save(tollPlaza142);
        tollPlaza143 = tollPlazaRepository.save(tollPlaza143);
        tollPlaza144 = tollPlazaRepository.save(tollPlaza144);
        tollPlaza145 = tollPlazaRepository.save(tollPlaza145);
        tollPlaza146 = tollPlazaRepository.save(tollPlaza146);
        tollPlaza147 = tollPlazaRepository.save(tollPlaza147);
        tollPlaza148 = tollPlazaRepository.save(tollPlaza148);
        tollPlaza149 = tollPlazaRepository.save(tollPlaza149);

        tollPlaza150 = tollPlazaRepository.save(tollPlaza150);
        tollPlaza151 = tollPlazaRepository.save(tollPlaza151);
        tollPlaza152 = tollPlazaRepository.save(tollPlaza152);
        tollPlaza153 = tollPlazaRepository.save(tollPlaza153);
        tollPlaza154 = tollPlazaRepository.save(tollPlaza154);
        tollPlaza155 = tollPlazaRepository.save(tollPlaza155);

        tollPlaza156 = tollPlazaRepository.save(tollPlaza156);
        tollPlaza157 = tollPlazaRepository.save(tollPlaza157);
        tollPlaza158 = tollPlazaRepository.save(tollPlaza158);
        tollPlaza159 = tollPlazaRepository.save(tollPlaza159);
        tollPlaza160 = tollPlazaRepository.save(tollPlaza160);
        tollPlaza161 = tollPlazaRepository.save(tollPlaza161);
        tollPlaza162 = tollPlazaRepository.save(tollPlaza162);
        tollPlaza163 = tollPlazaRepository.save(tollPlaza163);

        tollPlaza164 = tollPlazaRepository.save(tollPlaza164);
        tollPlaza165 = tollPlazaRepository.save(tollPlaza165);
        tollPlaza166 = tollPlazaRepository.save(tollPlaza166);
        tollPlaza167 = tollPlazaRepository.save(tollPlaza167);
        System.out.println("    ✓ Created " + tollPlazaRepository.count() + " toll plazas");
        
        System.out.println("  🚗 Creating vehicles with Indian registration numbers...");
        Vehicle adminVehicle = new Vehicle("MH01AA0001", VehicleType.CAR, adminUser); 
        Vehicle vehicle1 = new Vehicle("MH12AB1234", VehicleType.CAR, user1);        
        Vehicle vehicle2 = new Vehicle("MH14CD5678", VehicleType.TRUCK, user1);     
        Vehicle vehicle3 = new Vehicle("DL01EF9012", VehicleType.MOTORCYCLE, user2);  
        Vehicle vehicle4 = new Vehicle("KA05GH3456", VehicleType.CAR, user3);      
        Vehicle vehicle5 = new Vehicle("TN09JK7890", VehicleType.BUS, user2);       
        Vehicle vehicle6 = new Vehicle("GJ01MN2345", VehicleType.AUTO_RICKSHAW, user3); 
        
        adminVehicle = vehicleRepository.save(adminVehicle);
        vehicle1 = vehicleRepository.save(vehicle1);
        vehicle2 = vehicleRepository.save(vehicle2);
        vehicle3 = vehicleRepository.save(vehicle3);
        vehicle4 = vehicleRepository.save(vehicle4);
        vehicle5 = vehicleRepository.save(vehicle5);
        vehicle6 = vehicleRepository.save(vehicle6);
        System.out.println("    ✓ Created " + vehicleRepository.count() + " vehicles");

        System.out.println("  🏷️ Skipping per-vehicle-type toll rates (Schema B uses flat plaza rate)");
        
        System.out.println("  💳 Creating sample transactions across Maharashtra and Indian toll plazas...");

        Transaction transaction1 = new Transaction(new BigDecimal("145.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user1, tollPlaza1, vehicle1);
        transaction1.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction1.setTransactionReference("TXN_" + System.currentTimeMillis() + "_001");
        transaction1.setPaymentMethod("UPI");
        transaction1.setPaymentGateway("RAZORPAY");

        Transaction transaction2 = new Transaction(new BigDecimal("280.00"), 
                Transaction.TransactionType.TOLL_PAYMENT, user1, tollPlaza2, vehicle2);
        transaction2.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction2.setTransactionReference("TXN_" + System.currentTimeMillis() + "_002");
        transaction2.setPaymentMethod("CARD");
        transaction2.setPaymentGateway("STRIPE");

        Transaction transaction3 = new Transaction(new BigDecimal("55.00"), 
                Transaction.TransactionType.TOLL_PAYMENT, user2, tollPlaza3, vehicle3);
        transaction3.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction3.setTransactionReference("TXN_" + System.currentTimeMillis() + "_003");
        transaction3.setPaymentMethod("UPI");
        transaction3.setPaymentGateway("RAZORPAY");

        Transaction transaction4 = new Transaction(new BigDecimal("65.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user3, tollPlaza4, vehicle4);
        transaction4.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction4.setTransactionReference("TXN_" + System.currentTimeMillis() + "_004");
        transaction4.setPaymentMethod("WALLET");
        transaction4.setPaymentGateway("RAZORPAY");

        Transaction transaction5 = new Transaction(new BigDecimal("170.00"), 
                Transaction.TransactionType.TOLL_PAYMENT, user2, tollPlaza6, vehicle5);
        transaction5.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction5.setTransactionReference("TXN_" + System.currentTimeMillis() + "_005");
        transaction5.setPaymentMethod("NET_BANKING");
        transaction5.setPaymentGateway("RAZORPAY");

        Transaction transaction6 = new Transaction(new BigDecimal("22.00"), 
                Transaction.TransactionType.TOLL_PAYMENT, user3, tollPlaza8, vehicle6);
        transaction6.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction6.setTransactionReference("TXN_" + System.currentTimeMillis() + "_006");
        transaction6.setPaymentMethod("UPI");
        transaction6.setPaymentGateway("RAZORPAY");

        Transaction transaction7 = new Transaction(new BigDecimal("65.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user1, tollPlaza10, vehicle1);
        transaction7.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction7.setTransactionReference("TXN_" + System.currentTimeMillis() + "_007");
        transaction7.setPaymentMethod("CARD");
        transaction7.setPaymentGateway("STRIPE");

        Transaction transaction8 = new Transaction(new BigDecimal("36.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user2, tollPlaza12, vehicle3);
        transaction8.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction8.setTransactionReference("TXN_" + System.currentTimeMillis() + "_008");
        transaction8.setPaymentMethod("UPI");
        transaction8.setPaymentGateway("RAZORPAY");

        Transaction transaction9 = new Transaction(new BigDecimal("45.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user3, tollPlaza14, vehicle4);
        transaction9.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction9.setTransactionReference("TXN_" + System.currentTimeMillis() + "_009");
        transaction9.setPaymentMethod("WALLET");
        transaction9.setPaymentGateway("RAZORPAY");

        Transaction transaction10 = new Transaction(new BigDecimal("110.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user2, tollPlaza16, vehicle5);
        transaction10.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction10.setTransactionReference("TXN_" + System.currentTimeMillis() + "_010");
        transaction10.setPaymentMethod("NET_BANKING");
        transaction10.setPaymentGateway("RAZORPAY");
  
        Transaction transaction11 = new Transaction(new BigDecimal("28.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user1, tollPlaza20, vehicle6);
        transaction11.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction11.setTransactionReference("TXN_" + System.currentTimeMillis() + "_011");
        transaction11.setPaymentMethod("UPI");
        transaction11.setPaymentGateway("RAZORPAY");

        Transaction transaction12 = new Transaction(new BigDecimal("95.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user3, tollPlaza21, vehicle1);
        transaction12.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        transaction12.setTransactionReference("TXN_" + System.currentTimeMillis() + "_012");
        transaction12.setPaymentMethod("CARD");
        transaction12.setPaymentGateway("STRIPE");


        Transaction transaction13 = new Transaction(new BigDecimal("85.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user1, tollPlaza22, vehicle4);
        transaction13.setPaymentStatus(Transaction.PaymentStatus.PENDING);
        transaction13.setTransactionReference("TXN_" + System.currentTimeMillis() + "_013");
        transaction13.setPaymentMethod("UPI");
        transaction13.setPaymentGateway("RAZORPAY");

        Transaction transaction14 = new Transaction(new BigDecimal("120.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user2, tollPlaza23, vehicle1);
        transaction14.setPaymentStatus(Transaction.PaymentStatus.FAILED);
        transaction14.setTransactionReference("TXN_" + System.currentTimeMillis() + "_014");
        transaction14.setPaymentMethod("CARD");
        transaction14.setPaymentGateway("STRIPE");
        transaction14.setFailureReason("Insufficient funds");

        Transaction transaction15 = new Transaction(new BigDecimal("75.00"),
                Transaction.TransactionType.TOLL_PAYMENT, user3, tollPlaza24, vehicle2);
        transaction15.setPaymentStatus(Transaction.PaymentStatus.PENDING);
        transaction15.setTransactionReference("TXN_" + System.currentTimeMillis() + "_015");
        transaction15.setPaymentMethod("NET_BANKING");
        transaction15.setPaymentGateway("RAZORPAY");
        
        transactionRepository.save(transaction1);
        transactionRepository.save(transaction2);
        transactionRepository.save(transaction3);
        transactionRepository.save(transaction4);
        transactionRepository.save(transaction5);
        transactionRepository.save(transaction6);
        transactionRepository.save(transaction7);
        transactionRepository.save(transaction8);
        transactionRepository.save(transaction9);
        transactionRepository.save(transaction10);
        transactionRepository.save(transaction11);
        transactionRepository.save(transaction12);
        transactionRepository.save(transaction13);
        transactionRepository.save(transaction14);
        transactionRepository.save(transaction15);
        System.out.println("    ✓ Created " + transactionRepository.count() + " transactions");
        
        System.out.println("  🎫 Creating sample support tickets...");
        createSampleSupportTickets();
    }
    
    private void printTestData() {
        System.out.println("\n📊 DATABASE RELATIONSHIPS VERIFICATION:");
        System.out.println("==========================================");

        System.out.println("👥 USERS AND THEIR VEHICLES:");
        userRepository.findAll().forEach(user -> {
            System.out.println("User: " + user.getFullName() + " (" + user.getEmail() + ")");
            vehicleRepository.findByUserId(user.getId()).forEach(vehicle -> {
                System.out.println("  └─ Vehicle: " + vehicle.getLicensePlate() + 
                                 " (" + vehicle.getVehicleType() + ")");
            });
        });

        System.out.println("\n🏢 TOLL PLAZAS:");
        tollPlazaRepository.findAll().forEach(tollPlaza -> {
            System.out.println("Toll Plaza: " + tollPlaza.getName() + 
                             " | Rate: ₹" + (tollPlaza.getRate() != null ? tollPlaza.getRate() : BigDecimal.ZERO));
        });

        System.out.println("\n💳 RECENT TRANSACTIONS:");
        transactionRepository.findAll().forEach(transaction -> {
            Long vehicleId = transaction.getVehicle() != null ? transaction.getVehicle().getId() : null;
            System.out.println("₹" + transaction.getAmount() +
                             " | " + transaction.getTransactionType() +
                             " | Vehicle ID: " + vehicleId +
                             " | Transaction ID: " + transaction.getId());
        });
        
        System.out.println("==========================================\n");
    }
    
    private void printApiEndpoints() {
        System.out.println("🔗 API ENDPOINTS TO TEST:");
        System.out.println("========================");
        int resolvedPort = 8081;
        try {
            if (webServerApplicationContext != null && webServerApplicationContext.getWebServer() != null) {
                resolvedPort = webServerApplicationContext.getWebServer().getPort();
            } else {
                String sysProp = System.getProperty("server.port");
                if (sysProp != null && !sysProp.isBlank()) {
                    resolvedPort = Integer.parseInt(sysProp.trim());
                } else {
                    String env = System.getenv().getOrDefault("SERVER_PORT", "8081");
                    resolvedPort = Integer.parseInt(env);
                }
            }
        } catch (Exception ignored) { }
        String base = "http://localhost:" + resolvedPort;
        System.out.println("GET " + base + "/api/users");
        System.out.println("GET " + base + "/api/users/with-vehicles");
        System.out.println("GET " + base + "/api/vehicles");
        System.out.println("GET " + base + "/api/vehicles/user/1");
        System.out.println("GET " + base + "/api/toll-plazas");
        System.out.println("GET " + base + "/api/toll-plazas/with-transactions");
        System.out.println("GET " + base + "/api/transactions");
        System.out.println("GET " + base + "/api/transactions/user/1");
        System.out.println("========================\n");
    }
    
    private void createSampleSupportTickets() {
        try {
            long existingTickets = supportTicketRepository.count();
            if (existingTickets > 0) {
                System.out.println("    ⚠️ Support tickets already exist (" + existingTickets + "), skipping creation.");
                return;
            }

            List<User> users = userRepository.findAll();
            if (users.isEmpty()) {
                System.out.println("    ❌ No users found, cannot create support tickets.");
                return;
            }

            List<TollPlaza> plazas = tollPlazaRepository.findAll();
            
            User user1 = users.stream().filter(u -> "johndoe".equals(u.getUsername())).findFirst().orElse(users.get(0));
            User user2 = users.stream().filter(u -> "janesmith".equals(u.getUsername())).findFirst().orElse(users.get(0));
            User user3 = users.stream().filter(u -> "mikejohnson".equals(u.getUsername())).findFirst().orElse(users.get(0));

            com.example.toll_plaza_system.entity.SupportTicket ticket1 = new com.example.toll_plaza_system.entity.SupportTicket();
            ticket1.setTicketNumber("TPS000001");
            ticket1.setUser(user1);
            ticket1.setProblemCategory("payment_failure");
            ticket1.setProblemTitle("Payment deducted but toll gate didn't open");
            ticket1.setProblemDescription("I was charged Rs. 145 for Mumbai-Pune Expressway toll but the gate didn't open. The transaction shows as successful in my bank statement but I had to pay again at the toll plaza. Please refund the duplicate charge.");
            ticket1.setTransactionId("TXN_001_DUPLICATE");
            ticket1.setAmountInvolved(new BigDecimal("145.00"));
            ticket1.setPriority(com.example.toll_plaza_system.entity.SupportTicket.TicketPriority.HIGH);
            ticket1.setStatus(com.example.toll_plaza_system.entity.SupportTicket.TicketStatus.OPEN);
            if (!plazas.isEmpty()) {
                ticket1.setTollPlaza(plazas.get(0)); 
            }
            ticket1 = supportTicketRepository.save(ticket1);

            com.example.toll_plaza_system.entity.SupportTicket ticket2 = new com.example.toll_plaza_system.entity.SupportTicket();
            ticket2.setTicketNumber("TPS000002");
            ticket2.setUser(user2);
            ticket2.setProblemCategory("wallet_issues");
            ticket2.setProblemTitle("Wallet balance not updated after recharge");
            ticket2.setProblemDescription("I added Rs. 1000 to my wallet 2 hours ago but the balance is still showing as Rs. 50. The money has been debited from my bank account. Transaction ID: WALLET_RECHARGE_001");
            ticket2.setTransactionId("WALLET_RECHARGE_001");
            ticket2.setAmountInvolved(new BigDecimal("1000.00"));
            ticket2.setPriority(com.example.toll_plaza_system.entity.SupportTicket.TicketPriority.MEDIUM);
            ticket2.setStatus(com.example.toll_plaza_system.entity.SupportTicket.TicketStatus.IN_PROGRESS);
            ticket2.setAdminNotes("Under investigation by payments team");
            ticket2 = supportTicketRepository.save(ticket2);

            com.example.toll_plaza_system.entity.TicketResponse response1 = new com.example.toll_plaza_system.entity.TicketResponse();
            response1.setSupportTicket(ticket2);
            response1.setResponseMessage("Thank you for reporting this issue. We have identified a delay in wallet recharge processing. Our technical team is working on it and your wallet will be updated within the next 2 hours.");
            response1.setResponseType(com.example.toll_plaza_system.entity.TicketResponse.ResponseType.ADMIN_RESPONSE);
            ticketResponseRepository.save(response1);

            com.example.toll_plaza_system.entity.SupportTicket ticket3 = new com.example.toll_plaza_system.entity.SupportTicket();
            ticket3.setTicketNumber("TPS000003");
            ticket3.setUser(user3);
            ticket3.setProblemCategory("transaction_discrepancy");
            ticket3.setProblemTitle("Charged wrong amount for motorcycle");
            ticket3.setProblemDescription("I was charged Rs. 135 for my motorcycle at Khalapur toll plaza but the rate should be Rs. 55 for motorcycles. Please correct the charges.");
            ticket3.setTransactionId("TXN_MC_WRONG_RATE");
            ticket3.setAmountInvolved(new BigDecimal("135.00"));
            ticket3.setPriority(com.example.toll_plaza_system.entity.SupportTicket.TicketPriority.MEDIUM);
            ticket3.setStatus(com.example.toll_plaza_system.entity.SupportTicket.TicketStatus.PENDING_USER_RESPONSE);
            if (plazas.size() > 2) {
                ticket3.setTollPlaza(plazas.get(2)); 
            }
            ticket3 = supportTicketRepository.save(ticket3);

            com.example.toll_plaza_system.entity.TicketResponse response2 = new com.example.toll_plaza_system.entity.TicketResponse();
            response2.setSupportTicket(ticket3);
            response2.setResponseMessage("Thank you for contacting us. We have reviewed your transaction and it appears there might have been a vehicle type misclassification. Could you please confirm your vehicle registration number and attach a photo of your motorcycle for verification?");
            response2.setResponseType(com.example.toll_plaza_system.entity.TicketResponse.ResponseType.ADMIN_RESPONSE);
            ticketResponseRepository.save(response2);

            com.example.toll_plaza_system.entity.SupportTicket ticket4 = new com.example.toll_plaza_system.entity.SupportTicket();
            ticket4.setTicketNumber("TPS000004");
            ticket4.setUser(user1);
            ticket4.setProblemCategory("account_problems");
            ticket4.setProblemTitle("Unable to login to my account");
            ticket4.setProblemDescription("I forgot my password and the reset email is not coming to my inbox. I have checked spam folder as well. Please help me reset my password.");
            ticket4.setPriority(com.example.toll_plaza_system.entity.SupportTicket.TicketPriority.MEDIUM);
            ticket4.setStatus(com.example.toll_plaza_system.entity.SupportTicket.TicketStatus.RESOLVED);
            ticket4.setResolvedAt(LocalDateTime.now().minusDays(1));
            ticket4.setResolutionDescription("Password reset link sent to alternate email address provided by user");
            ticket4 = supportTicketRepository.save(ticket4);

            com.example.toll_plaza_system.entity.TicketResponse response3 = new com.example.toll_plaza_system.entity.TicketResponse();
            response3.setSupportTicket(ticket4);
            response3.setResponseMessage("We can see that password reset emails are being blocked by your email provider. Could you provide an alternate email address where we can send the reset link?");
            response3.setResponseType(com.example.toll_plaza_system.entity.TicketResponse.ResponseType.ADMIN_RESPONSE);
            ticketResponseRepository.save(response3);
            
            com.example.toll_plaza_system.entity.TicketResponse response4 = new com.example.toll_plaza_system.entity.TicketResponse();
            response4.setSupportTicket(ticket4);
            response4.setResponseMessage("Yes, please send the reset link to john.doe.backup@gmail.com");
            response4.setResponseType(com.example.toll_plaza_system.entity.TicketResponse.ResponseType.USER_RESPONSE);
            response4.setUser(user1);
            ticketResponseRepository.save(response4);
            
            com.example.toll_plaza_system.entity.TicketResponse response5 = new com.example.toll_plaza_system.entity.TicketResponse();
            response5.setSupportTicket(ticket4);
            response5.setResponseMessage("Perfect! I have sent the password reset link to your alternate email address. Please check your inbox and follow the instructions. This ticket has been resolved.");
            response5.setResponseType(com.example.toll_plaza_system.entity.TicketResponse.ResponseType.ADMIN_RESPONSE);
            ticketResponseRepository.save(response5);

            com.example.toll_plaza_system.entity.SupportTicket ticket5 = new com.example.toll_plaza_system.entity.SupportTicket();
            ticket5.setTicketNumber("TPS000005");
            ticket5.setUser(user2);
            ticket5.setProblemCategory("technical_problems");
            ticket5.setProblemTitle("App crashes when trying to pay toll");
            ticket5.setProblemDescription("The mobile app crashes every time I try to make a payment. This has been happening since yesterday. I have tried restarting the app and my phone but the problem persists. Phone: iPhone 13, iOS 16.4");
            ticket5.setPriority(com.example.toll_plaza_system.entity.SupportTicket.TicketPriority.HIGH);
            ticket5.setStatus(com.example.toll_plaza_system.entity.SupportTicket.TicketStatus.OPEN);
            ticket5 = supportTicketRepository.save(ticket5);

            com.example.toll_plaza_system.entity.SupportTicket ticket6 = new com.example.toll_plaza_system.entity.SupportTicket();
            ticket6.setTicketNumber("TPS000006");
            ticket6.setUser(user3);
            ticket6.setProblemCategory("general_inquiry");
            ticket6.setProblemTitle("How to get monthly pass for frequent travel?");
            ticket6.setProblemDescription("I travel from Mumbai to Pune daily for work. Are there any monthly passes or discounted rates available for frequent travelers? What are the requirements and how do I apply?");
            ticket6.setPriority(com.example.toll_plaza_system.entity.SupportTicket.TicketPriority.LOW);
            ticket6.setStatus(com.example.toll_plaza_system.entity.SupportTicket.TicketStatus.CLOSED);
            ticket6.setClosedAt(LocalDateTime.now().minusDays(2));
            ticket6 = supportTicketRepository.save(ticket6);

            com.example.toll_plaza_system.entity.TicketResponse response6 = new com.example.toll_plaza_system.entity.TicketResponse();
            response6.setSupportTicket(ticket6);
            response6.setResponseMessage("Thank you for your inquiry. We currently offer a 15% discount for users with our Premium membership. You can apply for a monthly pass through our website under 'Membership Plans'. The monthly pass costs Rs. 2500 and provides unlimited travel on Mumbai-Pune Expressway. Visit our website for more details and application process.");
            response6.setResponseType(com.example.toll_plaza_system.entity.TicketResponse.ResponseType.ADMIN_RESPONSE);
            ticketResponseRepository.save(response6);

            com.example.toll_plaza_system.entity.SupportTicket ticket7 = new com.example.toll_plaza_system.entity.SupportTicket();
            ticket7.setTicketNumber("TPS000007");
            ticket7.setUser(user1);
            ticket7.setProblemCategory("billing_inquiry");
            ticket7.setProblemTitle("Need receipt for corporate reimbursement");
            ticket7.setProblemDescription("I need a detailed invoice/receipt for all my toll payments in March 2024 for corporate reimbursement. The current receipts don't have enough detail for accounting purposes. Transaction IDs: TXN001, TXN002, TXN003");
            ticket7.setPriority(com.example.toll_plaza_system.entity.SupportTicket.TicketPriority.MEDIUM);
            ticket7.setStatus(com.example.toll_plaza_system.entity.SupportTicket.TicketStatus.OPEN);
            ticket7 = supportTicketRepository.save(ticket7);

            com.example.toll_plaza_system.entity.SupportTicket ticket8 = new com.example.toll_plaza_system.entity.SupportTicket();
            ticket8.setTicketNumber("TPS000008");
            ticket8.setUser(user2);
            ticket8.setProblemCategory("feature_request");
            ticket8.setProblemTitle("Add support for Google Pay integration");
            ticket8.setProblemDescription("Currently you only support UPI through specific apps. Please add direct Google Pay integration so we can pay through Google Pay app directly.");
            ticket8.setPriority(com.example.toll_plaza_system.entity.SupportTicket.TicketPriority.LOW);
            ticket8.setStatus(com.example.toll_plaza_system.entity.SupportTicket.TicketStatus.CANCELLED);
            ticket8.setAdminNotes("Feature request logged with product team for future consideration");
            ticket8 = supportTicketRepository.save(ticket8);
            
            System.out.println("    ✓ Created " + supportTicketRepository.count() + " sample support tickets with various statuses and priorities");
            System.out.println("    ✓ Created " + ticketResponseRepository.count() + " ticket responses");
            System.out.println("      - Open tickets: 4");
            System.out.println("      - In Progress tickets: 1");
            System.out.println("      - Pending User Response tickets: 1");
            System.out.println("      - Resolved tickets: 1");
            System.out.println("      - Closed tickets: 1");
            System.out.println("      - Cancelled tickets: 1");
            
        } catch (Exception e) {
            System.err.println("    ❌ Error creating sample support tickets: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
