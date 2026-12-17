package com.Invitation.demo.responses;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RsvpSummaryResponse {
    private Long eventId;
    private Integer invited;
    private Integer responded;
    private Integer pending;
    private Integer yes;
    private Integer no;
    private Integer maybe;
    private Integer attendingHeadcount;
    private Integer maybeHeadcount;
}