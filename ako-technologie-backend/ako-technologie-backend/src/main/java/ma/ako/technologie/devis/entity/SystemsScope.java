package ma.ako.technologie.devis.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Embeddable
public record SystemsScope(
    @NotNull @Min(0) @Max(1000) @Column(name = "linux_server_count")
    Integer linuxServerCount,

    @NotNull @Min(0) @Max(1000) @Column(name = "windows_server_count")
    Integer windowsServerCount,

    @NotNull @Column(name = "active_directory_required")
    Boolean activeDirectoryRequired,

    @NotNull @Column(name = "virtualization_cluster")
    Boolean virtualizationCluster,

    @NotNull @Enumerated(EnumType.STRING) @Column(name = "backup_tier", length = 16)
    BackupTier backupTier
) {}
