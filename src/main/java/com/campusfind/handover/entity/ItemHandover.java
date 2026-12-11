package com.campusfind.handover.entity;

import com.campusfind.handover.entity.HandoverType;
import com.campusfind.claim.entity.Claim;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.location.entity.Office;
import com.campusfind.user.entity.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "ITEM_HANDOVERS", schema = "dbo")
public class ItemHandover {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "handover_id")
    private Integer handoverId;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private ItemReport report;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id")
    private Claim claim;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "officer_id", nullable = false)
    private User officer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "office_id", nullable = false)
    private Office office;

    @Enumerated(EnumType.STRING)
    @Column(name = "handover_type", nullable = false, length = 10)
    private HandoverType handoverType;

    @Column(name = "giver_name", nullable = false, length = 120)
    private String giverName;

    @Column(name = "recipient_name", nullable = false, length = 120)
    private String recipientName;

    @Column(name = "identity_verified", nullable = false)
    private boolean identityVerified;

    @Column(name = "handover_date", nullable = false, updatable = false)
    private LocalDateTime handoverDate;

    @Column(name = "notes", length = 1000)
    private String notes;

    @PrePersist void onCreate() {
        if (publicId == null) publicId = UUID.randomUUID();
        if (handoverDate == null) handoverDate = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Integer getHandoverId() { return handoverId; }
    public void setHandoverId(Integer handoverId) { this.handoverId = handoverId; }
    public UUID getPublicId() { return publicId; }
    public void setPublicId(UUID publicId) { this.publicId = publicId; }
    public ItemReport getReport() { return report; }
    public void setReport(ItemReport report) { this.report = report; }
    public Claim getClaim() { return claim; }
    public void setClaim(Claim claim) { this.claim = claim; }
    public User getOfficer() { return officer; }
    public void setOfficer(User officer) { this.officer = officer; }
    public Office getOffice() { return office; }
    public void setOffice(Office office) { this.office = office; }
    public HandoverType getHandoverType() { return handoverType; }
    public void setHandoverType(HandoverType handoverType) { this.handoverType = handoverType; }
    public String getGiverName() { return giverName; }
    public void setGiverName(String giverName) { this.giverName = giverName; }
    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public boolean isIdentityVerified() { return identityVerified; }
    public void setIdentityVerified(boolean identityVerified) { this.identityVerified = identityVerified; }
    public LocalDateTime getHandoverDate() { return handoverDate; }
    public void setHandoverDate(LocalDateTime handoverDate) { this.handoverDate = handoverDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
