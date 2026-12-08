package com.icc.assignment.service;

import com.icc.assignment.dto.TeamResponse;
import com.icc.assignment.mapper.TeamMapper;
import com.icc.assignment.dao.TeamDao;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamService {

    private final TeamDao teamDao;
    private final TeamMapper teamMapper;

    public TeamService(TeamDao teamDao, TeamMapper teamMapper) {
        this.teamDao = teamDao;
        this.teamMapper = teamMapper;
    }

    public List<TeamResponse> listTeams() {
        return teamDao.findAllOrderedById().stream()
                .map(teamMapper::toResponse)
                .toList();
    }
}
