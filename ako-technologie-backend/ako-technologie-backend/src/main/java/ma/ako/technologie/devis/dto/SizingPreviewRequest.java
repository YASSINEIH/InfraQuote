package ma.ako.technologie.devis.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import ma.ako.technologie.devis.entity.NetworkScope;
import ma.ako.technologie.devis.entity.SecurityScope;
import ma.ako.technologie.devis.entity.SystemsScope;

public record SizingPreviewRequest(
    @NotNull @Valid NetworkScope network,
    @NotNull @Valid SystemsScope systems,
    @NotNull @Valid SecurityScope security
) {}
