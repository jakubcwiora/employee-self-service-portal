/**
 * Wyznaczanie faktycznego akceptującego kroku (RB-01, RB-02, D-02, D-03, D-09, D-12..D-14).
 * <p>
 * Czysta Java: pakiet nie importuje Springa, JPA ani encji. Dane o strukturze firmy
 * i nieobecnościach przychodzą przez porty {@link pl.zpo.dashboard.workflow.approver.OrgDirectory}
 * i {@link pl.zpo.dashboard.workflow.approver.AvailabilityCalendar}.
 * <p>
 * Adnotacja {@code @NullMarked} nie dziedziczy się na podpakiety: każdy podpakiet ma własny plik.
 */
@NullMarked
package pl.zpo.dashboard.workflow.approver;

import org.jspecify.annotations.NullMarked;
