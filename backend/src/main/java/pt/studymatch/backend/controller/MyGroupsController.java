
package pt.studymatch.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import pt.studymatch.backend.dto.MyGroupResponse;
import pt.studymatch.backend.model.UserAccount;
import pt.studymatch.backend.repository.UserAccountRepository;
import pt.studymatch.backend.service.MyGroupsService;

@RestController
@RequestMapping("/api/me/groups")
public class MyGroupsController {

    private final MyGroupsService myGroupsService;

    private final UserAccountRepository userAccounts;

    public MyGroupsController(
            MyGroupsService myGroupsService,
            UserAccountRepository userAccounts) {

        this.myGroupsService = myGroupsService;
        this.userAccounts = userAccounts;
    }

    @GetMapping
    public List<MyGroupResponse> list(
            Authentication authentication) {

        UserAccount account = userAccounts
                .findByUsernameIgnoreCase(
                        authentication.getName()
                )
                .filter(UserAccount::isEnabled)
                .filter(user ->
                        "ROLE_STUDENT".equals(user.getRole())
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Conta de estudante invalida."
                        )
                );

        if (account.getStudent() == null) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A conta nao esta associada a um estudante."
            );
        }

        return myGroupsService.listForStudent(
                account.getStudent().getId()
        );
    }
}
