package ma.ako.technologie.devis.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Network parameters: used both as request payload and as embedded columns of {@link Devis}. */
@Embeddable
public record NetworkScope(
    @NotNull @Min(1) @Max(200) @Column(name = "branch_count")
    Integer branchCount,

    @NotNull @Column(name = "vlan_segmentation")
    Boolean vlanSegmentation,

    @NotNull @Min(0) @Max(500) @Column(name = "vpn_tunnel_count")
    Integer vpnTunnelCount,

    @NotNull @Enumerated(EnumType.STRING) @Column(name = "firewall_tier", length = 16)
    FirewallTier firewallTier,

    @NotNull @Column(name = "managed_wifi")
    Boolean managedWifi
) {}
