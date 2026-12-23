package com.campus.lending;

import com.campus.lending.dto.auth.AuthResponseDTO;
import com.campus.lending.dto.auth.LoginRequestDTO;
import com.campus.lending.dto.auth.RegisterRequestDTO;
import com.campus.lending.dto.category.CategoryResponseDTO;
import com.campus.lending.dto.category.CreateCategoryRequestDTO;
import com.campus.lending.dto.equipment.CreateEquipmentRequestDTO;
import com.campus.lending.dto.equipment.EquipmentResponseDTO;
import com.campus.lending.dto.equipment.UpdateEquipmentRequestDTO;
import com.campus.lending.dto.loan.CreateLoanRequestDTO;
import com.campus.lending.dto.loan.LoanResponseDTO;
import com.campus.lending.dto.notification.NotificationResponseDTO;
import com.campus.lending.model.LoanStatus;
import com.campus.lending.model.Role;
import com.campus.lending.model.User;
import com.campus.lending.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CampusEquipmentLendingIntegrationTests {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String registerStudentAndGetToken(String name, String email) {
        ResponseEntity<AuthResponseDTO> res = rest.postForEntity(
                "/api/v1/auth/register",
                new RegisterRequestDTO(name, email, "password123"),
                AuthResponseDTO.class
        );
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().getRole()).isEqualTo(Role.STUDENT);
        return res.getBody().getToken();
    }

    private String provisionStaffAndGetToken(String name, String email) {
        userRepository.save(new User(name, email.toLowerCase(), passwordEncoder.encode("staff123"), Role.STAFF));
        ResponseEntity<AuthResponseDTO> res = rest.postForEntity(
                "/api/v1/auth/login",
                new LoginRequestDTO(email, "staff123"),
                AuthResponseDTO.class
        );
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().getRole()).isEqualTo(Role.STAFF);
        return res.getBody().getToken();
    }

    private <T> HttpEntity<T> authEntity(T body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        if (body != null) {
            headers.setContentType(MediaType.APPLICATION_JSON);
        }
        return new HttpEntity<>(body, headers);
    }

    @Test
    void publicRegistrationAlwaysCreatesStudent_andOnlyStaffCanProvisionStaff() {
        // Attempt to pass role=STAFF in public registration payload -> must still create STUDENT
        Map<String, Object> escalationAttempt = Map.of(
                "name", "Sneaky User",
                "email", "sec-student@campus.edu",
                "password", "password123",
                "role", "STAFF"
        );
        ResponseEntity<AuthResponseDTO> regRes = rest.postForEntity(
                "/api/v1/auth/register",
                escalationAttempt,
                AuthResponseDTO.class
        );
        assertThat(regRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(regRes.getBody()).isNotNull();
        assertThat(regRes.getBody().getRole()).isEqualTo(Role.STUDENT);

        String studentToken = regRes.getBody().getToken();

        // Student cannot access staff-only endpoints or provision staff
        ResponseEntity<String> catAttempt = rest.postForEntity(
                "/api/v1/categories",
                authEntity(new CreateCategoryRequestDTO("Unauthorized-Cat", "Should fail"), studentToken),
                String.class
        );
        assertThat(catAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<String> staffCreateByStudent = rest.postForEntity(
                "/api/v1/auth/staff",
                authEntity(new RegisterRequestDTO("Fake Staff", "fake-staff@campus.edu", "password123"), studentToken),
                String.class
        );
        assertThat(staffCreateByStudent.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Unauthenticated call to /api/v1/auth/staff is rejected with 401
        ResponseEntity<String> unauthStaffCreate = rest.postForEntity(
                "/api/v1/auth/staff",
                new RegisterRequestDTO("Anon Staff", "anon-staff@campus.edu", "password123"),
                String.class
        );
        assertThat(unauthStaffCreate.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // Existing staff CAN provision a new staff member
        String existingStaffToken = provisionStaffAndGetToken("Admin Staff", "sec-admin@campus.edu");
        ResponseEntity<AuthResponseDTO> provisioned = rest.postForEntity(
                "/api/v1/auth/staff",
                authEntity(new RegisterRequestDTO("New Staff", "sec-newstaff@campus.edu", "password123"), existingStaffToken),
                AuthResponseDTO.class
        );
        assertThat(provisioned.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(provisioned.getBody()).isNotNull();
        assertThat(provisioned.getBody().getRole()).isEqualTo(Role.STAFF);
    }

    @Test
    void endToEndFlow_filterRequestApproveNotifyPickupReturn() {
        String staffToken = provisionStaffAndGetToken("Staff One", "e2e-staff@campus.edu");
        String studentToken = registerStudentAndGetToken("Alice", "e2e-alice@campus.edu");

        CategoryResponseDTO camCat = rest.postForEntity(
                "/api/v1/categories",
                authEntity(new CreateCategoryRequestDTO("Cameras-E2E", "Cameras"), staffToken),
                CategoryResponseDTO.class
        ).getBody();
        assertThat(camCat).isNotNull();

        EquipmentResponseDTO camera = rest.postForEntity(
                "/api/v1/equipment",
                authEntity(new CreateEquipmentRequestDTO("Canon R6", "CAM-E2E-1", "Body + 50mm lens", camCat.getId()), staffToken),
                EquipmentResponseDTO.class
        ).getBody();
        assertThat(camera).isNotNull();

        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(3);

        // 1. Student filters catalog by category and dates
        ResponseEntity<EquipmentResponseDTO[]> catalogRes = rest.exchange(
                "/api/v1/equipment?categoryId={cat}&startDate={s}&endDate={e}",
                HttpMethod.GET,
                authEntity(null, studentToken),
                EquipmentResponseDTO[].class,
                camCat.getId(), start, end
        );
        assertThat(catalogRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(catalogRes.getBody()).extracting(EquipmentResponseDTO::getId).contains(camera.getId());

        // 2. Student submits loan request
        LoanResponseDTO created = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(camera.getId(), start, end), studentToken),
                LoanResponseDTO.class
        ).getBody();
        assertThat(created).isNotNull();
        assertThat(created.getStatus()).isEqualTo(LoanStatus.PENDING);

        // 3. Staff approves loan
        LoanResponseDTO approved = rest.postForEntity(
                "/api/v1/loans/" + created.getId() + "/approve",
                authEntity(null, staffToken),
                LoanResponseDTO.class
        ).getBody();
        assertThat(approved).isNotNull();
        assertThat(approved.getStatus()).isEqualTo(LoanStatus.APPROVED);

        // 4. Student sees approval notification
        NotificationResponseDTO[] notifications = rest.exchange(
                "/api/v1/notifications",
                HttpMethod.GET,
                authEntity(null, studentToken),
                NotificationResponseDTO[].class
        ).getBody();
        assertThat(notifications).isNotEmpty();
        assertThat(notifications[0].getLoanRequestId()).isEqualTo(created.getId());
        assertThat(notifications[0].getMessage()).contains("APPROVED");

        // 5. Staff records pickup and return
        LoanResponseDTO pickedUp = rest.postForEntity(
                "/api/v1/loans/" + created.getId() + "/pickup",
                authEntity(null, staffToken),
                LoanResponseDTO.class
        ).getBody();
        assertThat(pickedUp).isNotNull();
        assertThat(pickedUp.getStatus()).isEqualTo(LoanStatus.CHECKED_OUT);
        assertThat(pickedUp.getPickupAt()).isNotNull();

        LoanResponseDTO returned = rest.postForEntity(
                "/api/v1/loans/" + created.getId() + "/return",
                authEntity(null, staffToken),
                LoanResponseDTO.class
        ).getBody();
        assertThat(returned).isNotNull();
        assertThat(returned.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(returned.getReturnedAt()).isNotNull();

        // 6. Student sees completed loan in history
        LoanResponseDTO[] history = rest.exchange(
                "/api/v1/loans",
                HttpMethod.GET,
                authEntity(null, studentToken),
                LoanResponseDTO[].class
        ).getBody();
        assertThat(history).anyMatch(l -> l.getId().equals(created.getId()) && l.getStatus() == LoanStatus.RETURNED);
    }

    @Test
    void concurrentOverlappingApprovals_onlyOneSucceeds_andOtherStudentCannotAccessWinningLoan() throws Exception {
        String staff1Token = provisionStaffAndGetToken("Staff A", "conc-staff1@campus.edu");
        String staff2Token = provisionStaffAndGetToken("Staff B", "conc-staff2@campus.edu");
        String student1Token = registerStudentAndGetToken("Student 1", "conc-s1@campus.edu");
        String student2Token = registerStudentAndGetToken("Student 2", "conc-s2@campus.edu");

        CategoryResponseDTO camCat = rest.postForEntity(
                "/api/v1/categories",
                authEntity(new CreateCategoryRequestDTO("Cameras-Conc", "Cameras"), staff1Token),
                CategoryResponseDTO.class
        ).getBody();

        EquipmentResponseDTO camera = rest.postForEntity(
                "/api/v1/equipment",
                authEntity(new CreateEquipmentRequestDTO("Sony FX3", "CAM-CONC-1", "Cinema camera", camCat.getId()), staff1Token),
                EquipmentResponseDTO.class
        ).getBody();

        LocalDate day1 = LocalDate.now().plusDays(5);
        LocalDate day3 = LocalDate.now().plusDays(7);
        LocalDate day2 = LocalDate.now().plusDays(6);
        LocalDate day4 = LocalDate.now().plusDays(8);

        // Pending requests do not reserve inventory, so both overlapping requests are accepted as PENDING
        LoanResponseDTO loan1 = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(camera.getId(), day1, day3), student1Token),
                LoanResponseDTO.class
        ).getBody();

        LoanResponseDTO loan2 = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(camera.getId(), day2, day4), student2Token),
                LoanResponseDTO.class
        ).getBody();

        // Two staff members concurrently attempt to approve overlapping requests for the same camera
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        Future<ResponseEntity<String>> f1 = pool.submit(() -> {
            barrier.await();
            return rest.postForEntity("/api/v1/loans/" + loan1.getId() + "/approve", authEntity(null, staff1Token), String.class);
        });
        Future<ResponseEntity<String>> f2 = pool.submit(() -> {
            barrier.await();
            return rest.postForEntity("/api/v1/loans/" + loan2.getId() + "/approve", authEntity(null, staff2Token), String.class);
        });

        ResponseEntity<String> r1 = f1.get(10, TimeUnit.SECONDS);
        ResponseEntity<String> r2 = f2.get(10, TimeUnit.SECONDS);
        pool.shutdown();

        List<HttpStatusCode> statuses = List.of(r1.getStatusCode(), r2.getStatusCode());
        assertThat(statuses).containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);

        // Verify another student cannot read or act on the winning loan
        Long winningLoanId = r1.getStatusCode() == HttpStatus.OK ? loan1.getId() : loan2.getId();
        String otherStudentToken = r1.getStatusCode() == HttpStatus.OK ? student2Token : student1Token;

        ResponseEntity<String> readAttempt = rest.exchange(
                "/api/v1/loans/" + winningLoanId,
                HttpMethod.GET,
                authEntity(null, otherStudentToken),
                String.class
        );
        assertThat(readAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<String> cancelAttempt = rest.postForEntity(
                "/api/v1/loans/" + winningLoanId + "/cancel",
                authEntity(null, otherStudentToken),
                String.class
        );
        assertThat(cancelAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void pickupBlockedUntilPreviousLoanReturned_andRetiredItemRejectsNewRequests() {
        String staffToken = provisionStaffAndGetToken("Staff Handover", "handover-staff@campus.edu");
        String studentToken = registerStudentAndGetToken("Student Handover", "handover-student@campus.edu");

        CategoryResponseDTO cat = rest.postForEntity(
                "/api/v1/categories",
                authEntity(new CreateCategoryRequestDTO("Mics-Handover", "Audio"), staffToken),
                CategoryResponseDTO.class
        ).getBody();

        EquipmentResponseDTO mic = rest.postForEntity(
                "/api/v1/equipment",
                authEntity(new CreateEquipmentRequestDTO("Shure SM7B", "MIC-HO-1", "Dynamic mic", cat.getId()), staffToken),
                EquipmentResponseDTO.class
        ).getBody();

        // Reject invalid date range where endDate < startDate
        ResponseEntity<String> invalidDates = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(mic.getId(), LocalDate.now().plusDays(5), LocalDate.now().plusDays(3)), studentToken),
                String.class
        );
        assertThat(invalidDates.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Non-overlapping approved loans
        LoanResponseDTO loanA = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(mic.getId(), LocalDate.now().plusDays(1), LocalDate.now().plusDays(2)), studentToken),
                LoanResponseDTO.class
        ).getBody();
        LoanResponseDTO loanB = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(mic.getId(), LocalDate.now().plusDays(3), LocalDate.now().plusDays(4)), studentToken),
                LoanResponseDTO.class
        ).getBody();

        assertThat(rest.postForEntity("/api/v1/loans/" + loanA.getId() + "/approve", authEntity(null, staffToken), LoanResponseDTO.class)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rest.postForEntity("/api/v1/loans/" + loanB.getId() + "/approve", authEntity(null, staffToken), LoanResponseDTO.class)
                .getStatusCode()).isEqualTo(HttpStatus.OK);

        // Pick up loan A, then attempt pickup of loan B before loan A is returned -> 409 Conflict
        assertThat(rest.postForEntity("/api/v1/loans/" + loanA.getId() + "/pickup", authEntity(null, staffToken), LoanResponseDTO.class)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rest.postForEntity("/api/v1/loans/" + loanB.getId() + "/pickup", authEntity(null, staffToken), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Return loan A -> now loan B pickup succeeds
        assertThat(rest.postForEntity("/api/v1/loans/" + loanA.getId() + "/return", authEntity(null, staffToken), LoanResponseDTO.class)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rest.postForEntity("/api/v1/loans/" + loanB.getId() + "/pickup", authEntity(null, staffToken), LoanResponseDTO.class)
                .getStatusCode()).isEqualTo(HttpStatus.OK);

        // Retire equipment -> new request rejected, historical loans remain accessible
        rest.exchange(
                "/api/v1/equipment/" + mic.getId(),
                HttpMethod.PUT,
                authEntity(new UpdateEquipmentRequestDTO(mic.getName(), mic.getAssetTag(), mic.getDescription(), cat.getId(), true), staffToken),
                EquipmentResponseDTO.class
        );
        ResponseEntity<String> retiredReq = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(mic.getId(), LocalDate.now().plusDays(10), LocalDate.now().plusDays(11)), studentToken),
                String.class
        );
        assertThat(retiredReq.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        LoanResponseDTO[] history = rest.exchange(
                "/api/v1/loans",
                HttpMethod.GET,
                authEntity(null, studentToken),
                LoanResponseDTO[].class
        ).getBody();
        assertThat(history).anyMatch(l -> l.getId().equals(loanA.getId()));
    }

    @Test
    void studentCanCancelPendingOrApproved_andDeclineCreatesNotification() {
        String staffToken = provisionStaffAndGetToken("Staff Workflow", "wf-staff@campus.edu");
        String studentToken = registerStudentAndGetToken("Student Workflow", "wf-student@campus.edu");

        CategoryResponseDTO cat = rest.postForEntity(
                "/api/v1/categories",
                authEntity(new CreateCategoryRequestDTO("Toolkits-WF", "Toolkits"), staffToken),
                CategoryResponseDTO.class
        ).getBody();

        EquipmentResponseDTO toolkit = rest.postForEntity(
                "/api/v1/equipment",
                authEntity(new CreateEquipmentRequestDTO("iFixit Kit", "TLK-WF-1", "Precision kit", cat.getId()), staffToken),
                EquipmentResponseDTO.class
        ).getBody();

        // Student submits and cancels an approved loan before pickup
        LoanResponseDTO loan1 = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(toolkit.getId(), LocalDate.now().plusDays(2), LocalDate.now().plusDays(3)), studentToken),
                LoanResponseDTO.class
        ).getBody();
        rest.postForEntity("/api/v1/loans/" + loan1.getId() + "/approve", authEntity(null, staffToken), LoanResponseDTO.class);

        LoanResponseDTO cancelled = rest.postForEntity(
                "/api/v1/loans/" + loan1.getId() + "/cancel",
                authEntity(null, studentToken),
                LoanResponseDTO.class
        ).getBody();
        assertThat(cancelled.getStatus()).isEqualTo(LoanStatus.CANCELLED);

        // Staff declines a pending loan -> notification created
        LoanResponseDTO loan2 = rest.postForEntity(
                "/api/v1/loans",
                authEntity(new CreateLoanRequestDTO(toolkit.getId(), LocalDate.now().plusDays(6), LocalDate.now().plusDays(7)), studentToken),
                LoanResponseDTO.class
        ).getBody();
        LoanResponseDTO declined = rest.postForEntity(
                "/api/v1/loans/" + loan2.getId() + "/decline",
                authEntity(null, staffToken),
                LoanResponseDTO.class
        ).getBody();
        assertThat(declined.getStatus()).isEqualTo(LoanStatus.DECLINED);

        NotificationResponseDTO[] notifications = rest.exchange(
                "/api/v1/notifications",
                HttpMethod.GET,
                authEntity(null, studentToken),
                NotificationResponseDTO[].class
        ).getBody();
        assertThat(notifications).anyMatch(n -> n.getLoanRequestId().equals(loan2.getId()) && n.getMessage().contains("DECLINED"));
    }
}
