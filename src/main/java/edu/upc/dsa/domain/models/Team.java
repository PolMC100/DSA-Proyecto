package edu.upc.dsa.domain.models;

import java.util.ArrayList;
import java.util.List;

public class Team {
    private String team;
    private List<Member> members = new ArrayList<>();

    public Team() { }

    public Team(String team, List<Member> members) {
        this.team = team;
        this.members = members;
    }

    public String getTeam() { return team; }
    public void setTeam(String team) { this.team = team; }
    public List<Member> getMembers() { return members; }
    public void setMembers(List<Member> members) { this.members = members; }
}
