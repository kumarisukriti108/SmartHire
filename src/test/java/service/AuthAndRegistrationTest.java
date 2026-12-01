package service;

import exception.AuthenticationException;
import exception.InvalidUserException;
import model.User;
import model.enums.UserRole;
import model.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testutil.TestDatabaseSupport;
import util.PasswordUtil;

import static org.junit.jupiter.api.Assertions.*;

class AuthAndRegistrationTest {

    private UserService userService;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
        userService = new UserService();
    }

    @Test
    void passwordHashingAndVerificationShouldMatchTrimmedSecret() {
        String hash = PasswordUtil.hashPassword("  MySecret99  ");
        assertEquals(64, hash.length());
        assertTrue(PasswordUtil.verifyPassword("MySecret99", hash));
        assertTrue(PasswordUtil.verifyPassword(" MySecret99 ", hash));
        assertFalse(PasswordUtil.verifyPassword("WrongPass", hash));
        assertFalse(PasswordUtil.verifyPassword(null, hash));
        assertFalse(PasswordUtil.verifyPassword("", hash));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword("   "));
    }

    @Test
    void registerAndLoginJobSeekerAndRecruiterShouldSucceed() throws Exception {
        boolean jsCreated = userService.registerUser(
                "Alice Candidate", "alice@smarthire.test", "Secret123", "Secret123", UserRole.JOB_SEEKER);
        boolean recCreated = userService.registerUser(
                "Bob Recruiter", "bob@smarthire.test", "Secret123", "Secret123", UserRole.RECRUITER);

        assertTrue(jsCreated);
        assertTrue(recCreated);

        User loggedInJs = userService.loginUser("ALICE@SMARTHIRE.TEST", "Secret123");
        assertNotNull(loggedInJs);
        assertEquals(UserRole.JOB_SEEKER, loggedInJs.getRole());
        assertEquals(UserStatus.ACTIVE, loggedInJs.getStatus());

        User loggedInRec = userService.loginUser("bob@smarthire.test", "Secret123");
        assertNotNull(loggedInRec);
        assertEquals(UserRole.RECRUITER, loggedInRec.getRole());
    }

    @Test
    void registerShouldRejectAdminRoleDuplicateEmailAndInvalidInputs() {
        assertThrows(InvalidUserException.class, () ->
                userService.registerUser("Admin Attacker", "x@test.com", "Secret123", "Secret123", UserRole.ADMIN));
        assertThrows(InvalidUserException.class, () ->
                userService.registerUser("Dup John", "john@smarthire.test", "Secret123", "Secret123", UserRole.JOB_SEEKER));
        assertThrows(InvalidUserException.class, () ->
                userService.registerUser("Mismatch", "m@test.com", "Secret123", "Other123", UserRole.JOB_SEEKER));
        assertThrows(InvalidUserException.class, () ->
                userService.registerUser("Short", "s@test.com", "123", "123", UserRole.JOB_SEEKER));
        assertThrows(InvalidUserException.class, () ->
                userService.registerUser("", "e@test.com", "Secret123", "Secret123", UserRole.JOB_SEEKER));
    }

    @Test
    void loginShouldRejectWrongPasswordAndInactiveUser() throws Exception {
        assertThrows(AuthenticationException.class, () ->
                userService.loginUser("john@smarthire.test", "WrongPassword"));
        assertThrows(AuthenticationException.class, () ->
                userService.loginUser("unknown@smarthire.test", "Password123"));

        userService.deactivateUser(3);
        AuthenticationException ex = assertThrows(AuthenticationException.class, () ->
                userService.loginUser("john@smarthire.test", "Password123"));
        assertTrue(ex.getMessage().toLowerCase().contains("inactive"));
    }
}
