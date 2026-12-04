package tn.fst.shared.dto;

/** Acknowledgement of an accepted CQRS command; the projection may still be pending. */
public record CommandReceipt(String idLog, String status) {}
