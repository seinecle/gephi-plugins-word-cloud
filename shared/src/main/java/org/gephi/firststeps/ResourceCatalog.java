package org.gephi.firststeps;

import com.google.gson.*;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

public final class ResourceCatalog {
    public record Resource(String id,String name,String url,String purpose,String inputs,String outputs,String access,String verified,List<String> provenance) {}
    private final Map<String,Resource> resources=new LinkedHashMap<>();
    public ResourceCatalog(List<Resource> entries,Workflow workflow){
        for(Resource r:entries){
            for(String s:new String[]{r.id,r.name,r.url,r.purpose,r.inputs,r.outputs,r.access,r.verified})if(s==null||s.isBlank())throw new IllegalArgumentException("Missing catalog field");
            if(!Set.of("cowo","gaze","similarity","vosviewer").contains(r.id)||resources.putIfAbsent(r.id,r)!=null)throw new IllegalArgumentException("Duplicate/unknown resource");
            URI url=URI.create(r.url);if(!"https".equals(url.getScheme())||url.getUserInfo()!=null||!Set.of("nocodefunctions.com","www.vosviewer.com").contains(url.getHost()))throw new IllegalArgumentException("Unapproved resource URL");
            LocalDate.parse(r.verified);
            if(r.provenance==null||r.provenance.isEmpty())throw new IllegalArgumentException("Missing provenance");
            for(String source:r.provenance)if(!"https".equals(URI.create(source).getScheme()))throw new IllegalArgumentException("Invalid provenance");
        }
        Set<String> used=new HashSet<>();for(var step:workflow.steps())for(var choice:step.choices())if(choice.action()!=null&&choice.action().startsWith("resource:")){String id=choice.action().substring(9);get(id);used.add(id);}
        if(!used.equals(resources.keySet()))throw new IllegalArgumentException("Orphan resources");
    }
    public static ResourceCatalog load(Workflow workflow){
        try(var in=ResourceCatalog.class.getResourceAsStream("/firststeps/resources.json")){
            Resource[] entries=new Gson().fromJson(new InputStreamReader(Objects.requireNonNull(in),StandardCharsets.UTF_8),Resource[].class);
            return new ResourceCatalog(Arrays.asList(entries),workflow);
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    public Resource get(String id){Resource r=resources.get(id);if(r==null)throw new IllegalArgumentException("Missing resource");return r;}
}
