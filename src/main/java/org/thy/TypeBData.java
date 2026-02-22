package org.thy;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TypeBData {

    private String origin;
    private String messageIdentity;
    private String priority;
    private String text;
    private String doubleSignature;
    private String smi;                // Standard Message Identifier, extracted from text
    private String smiVersion;
    private List<String> addressList = new ArrayList<>();
    private List<List<String>> shortAddressList = new ArrayList<>();
    private String routingIndicator;
    private boolean dupeToFollow = false;
    private String ryt;                // Reference to Your Text indicator, extracted from text
    private String rmt;                // Reference to My Text indicator, extracted from text
    private boolean pdm = false;
    private boolean cor = false;
    private boolean parted = false;
    private String partNo;
}

