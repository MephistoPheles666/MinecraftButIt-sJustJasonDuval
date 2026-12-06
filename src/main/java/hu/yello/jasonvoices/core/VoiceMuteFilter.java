package hu.yello.jasonvoices.core;

import java.util.Set;

public final class VoiceMuteFilter {
    private static final Set<String> VOCAL=Set.of("ambient","hurt","death","say","yes","no","trade","celebrate","angry","growl","bark","howl","whine","pant","whimper","scream","screech","roar","stare","imitate","warning","aggressive","aggro","beg","purr","purreow","hiss","sneeze","pre_sneeze","laugh","idle","squish","sleep","sniff","admiring_item","retreat","jealous","happy","chatter","chitter","call");
    public static boolean matches(String namespace,String path) {
        if(namespace.equals("jasonvoices") || !path.startsWith("entity.")) return false;
        String[] parts=path.split("\\.");
        if(parts.length<3) return false;
        String vocal=parts[2];
        return VOCAL.stream().anyMatch(word->vocal.equals(word)||vocal.startsWith(word+"_")||vocal.endsWith("_"+word));
    }
}
