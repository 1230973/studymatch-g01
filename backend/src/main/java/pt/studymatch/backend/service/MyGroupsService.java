
package pt.studymatch.backend.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.backend.dto.GroupMemberResponse;
import pt.studymatch.backend.dto.MyGroupResponse;
import pt.studymatch.backend.model.GroupFormationContext;
import pt.studymatch.backend.model.GroupGeneration;
import pt.studymatch.backend.model.GroupMembership;
import pt.studymatch.backend.model.StudentGroup;
import pt.studymatch.backend.repository.GroupMembershipRepository;

@Service
public class MyGroupsService {

    private final GroupMembershipRepository memberships;

    public MyGroupsService(
            GroupMembershipRepository memberships) {

        this.memberships = memberships;
    }

    @Transactional(readOnly = true)
    public List<MyGroupResponse> listForStudent(
            Long studentId) {

        return memberships
                .findByStudent_IdOrderByGeneration_GeneratedAtDescGeneration_IdDesc(
                        studentId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private MyGroupResponse toResponse(
            GroupMembership membership) {

        StudentGroup group =
                membership.getStudentGroup();

        GroupGeneration generation =
                membership.getGeneration();

        GroupFormationContext context =
                generation.getContext();

        List<GroupMemberResponse> members =
                memberships.findByStudentGroupId(
                                group.getId()
                        )
                        .stream()
                        .map(member ->
                                new GroupMemberResponse(
                                        member.getStudent()
                                                .getStudentNumber(),
                                        member.getStudent()
                                                .getName()
                                )
                        )
                        .sorted(
                                Comparator.comparing(
                                        GroupMemberResponse::studentNumber
                                )
                        )
                        .toList();

        return new MyGroupResponse(
                group.getId(),
                context.getId(),
                context.getName(),
                generation.getId(),
                generation.getGeneratedAt(),
                group.getGroupNumber(),
                group.getBalanceScore(),
                group.getExplanation(),
                members
        );
    }
}
