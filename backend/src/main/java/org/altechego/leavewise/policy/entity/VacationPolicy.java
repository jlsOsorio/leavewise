package org.altechego.leavewise.policy.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.altechego.leavewise.company.entity.Company;
import org.altechego.leavewise.policy.constants.VacationPolicyConstants;

@Entity
@Table(
        name = "vacation_policy",
        uniqueConstraints = @UniqueConstraint(
                name = VacationPolicyConstants.UNIQUE_CONSTRAINT,
                columnNames = {"company_id", "year"}))
@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class VacationPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "year", nullable = false)
    private Short year;

    @Column(name = "annual_days", nullable = false)
    private Integer annualDays;

    @Builder.Default
    @Column(name = "carry_over_allowed", nullable = false)
    private boolean carryOverAllowed = true;

    @Column(name = "carry_over_expiry_date")
    private LocalDate carryOverExpiryDate;


    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof VacationPolicy policy && id != null && id.equals(policy.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
